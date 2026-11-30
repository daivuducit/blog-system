package org.daivu.blogsystem.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.daivu.blogsystem.entity.Post;
import org.daivu.blogsystem.entity.User;
import org.daivu.blogsystem.notification.MailService;
import org.daivu.blogsystem.repository.PostRepository;
import org.daivu.blogsystem.repository.UserRepository;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class PostLikedConsumer {

    private static final String DEDUPE_KEY_PREFIX = "blog:notify:post-liked:";

    private final ObjectMapper objectMapper;
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final MailService mailService;
    private final RedissonClient redisson;

    @Value("${app.notification.like-dedupe-hours:24}")
    private long dedupeHours;

    @KafkaListener(topics = "${app.kafka.topics.post-liked}", groupId = "${spring.kafka.consumer.group-id}")
    public void onPostLiked(String payload) {
        PostLikedEvent event = parse(payload);

        Optional<Post> post = postRepository.findActiveWithAuthorById(event.postId());
        Optional<User> liker = userRepository.findByIdAndDeletedAtIsNull(event.likerId());
        if (post.isEmpty() || liker.isEmpty()) {
            log.info("Skip like notification (post or liker no longer available): eventId={}", event.eventId());
            return;
        }

        User owner = post.get().getAuthor();
        if (!owner.isEnabled()) {
            log.info("Skip like notification (owner account is disabled): eventId={}", event.eventId());
            return;
        }

        String dedupeKey = DEDUPE_KEY_PREFIX + event.postId() + ":" + event.likerId();
        if (!claim(dedupeKey)) {
            log.info("Skip duplicate like notification: eventId={}", event.eventId());
            return;
        }

        try {
            mailService.send(owner.getEmail(),
                    "Someone liked your post",
                    buildBody(owner, liker.get(), post.get()));
        } catch (RuntimeException ex) {
            release(dedupeKey);
            throw ex;
        }
    }

    private String buildBody(User owner, User liker, Post post) {
        String ownerName = owner.getFullName() != null && !owner.getFullName().isBlank()
                ? owner.getFullName() : owner.getUsername();
        return "Hi " + ownerName + ",\n\n"
                + liker.getUsername() + " liked your post \"" + post.getTitle() + "\".\n\n"
                + "-- Blog System";
    }

    private PostLikedEvent parse(String payload) {
        try {
            PostLikedEvent event = objectMapper.readValue(payload, PostLikedEvent.class);
            if (event.postId() == null || event.likerId() == null) {
                throw new IllegalArgumentException("postId and likerId are required");
            }
            return event;
        } catch (RuntimeException ex) {
            throw new InvalidEventException("Cannot parse post-liked event", ex);
        }
    }

    private boolean claim(String key) {
        try {
            RAtomicLong counter = redisson.getAtomicLong(key);
            long count = counter.incrementAndGet();
            if (counter.remainTimeToLive() == -1) {
                counter.expire(Duration.ofHours(dedupeHours));
            }
            return count == 1;
        } catch (RuntimeException ex) {
            log.warn("Notification dedupe unavailable, sending anyway: {}", ex.toString());
            return true;
        }
    }

    private void release(String key) {
        try {
            redisson.getAtomicLong(key).delete();
        } catch (RuntimeException ex) {
            log.warn("Could not release notification dedupe key: {}", ex.toString());
        }
    }
}
