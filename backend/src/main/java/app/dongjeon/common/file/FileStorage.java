package app.dongjeon.common.file;

public interface FileStorage {

    void save(String path, byte[] content);

    // 없는 파일이면 아무 일도 하지 않는다.
    void delete(String path);
}
