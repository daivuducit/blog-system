package org.daivu.blogsystem.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;

public interface FileStorageService {

    void store(MultipartFile file, String storedName);

    Resource load(String storedName);

    void delete(String storedName);

    void deleteOnRollback(String storedName);

    void deleteAfterCommit(Collection<String> storedNames);
}
