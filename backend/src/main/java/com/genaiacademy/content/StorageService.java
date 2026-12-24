package com.genaiacademy.content;

public interface StorageService {
    void put(String key, byte[] data);
    byte[] get(String key);
    void delete(String key);
}
