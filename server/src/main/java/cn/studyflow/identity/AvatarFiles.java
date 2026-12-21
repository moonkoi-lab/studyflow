package cn.studyflow.identity;

import cn.studyflow.task.TaskError;
import java.awt.image.BufferedImage;
import java.awt.RenderingHints;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.support.*;

/** 头像目录不在静态资源或应用部署目录内。只存服务端重新编码的 PNG，不保存原始文件。 */
@Component
class AvatarFiles {
    private final Path root;

    AvatarFiles(@Value("${studyflow.avatar-dir}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    private Path path(String key) {
        if (!key.matches("[a-f0-9]{32}\\.png")) throw TaskError.missing();
        return root.resolve(key);
    }

    /** 先读取真实格式和尺寸再解码，避免超大像素图耗尽堆。原始文件名不参与路径拼接。 */
    byte[] encode(MultipartFile file) {
        var invalid = new TaskError(400,"INVALID_IMAGE","请选择 5 MiB 以内、单边不超过 4096 像素的 JPG 或 PNG");
        if (file.isEmpty() || file.getSize()>5242880) throw invalid;
        try (var stream = new MemoryCacheImageInputStream(file.getInputStream())) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw invalid;
            var reader = readers.next();
            try {
                reader.setInput(stream);
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!Set.of("png","jpeg").contains(format) || !("image/"+format).equals(file.getContentType())) throw invalid;
                int w=reader.getWidth(0), h=reader.getHeight(0);
                if (w<1 || h<1 || Math.max(w,h)>4096) throw invalid;
                reader.addIIOReadWarningListener((source,message) -> { throw invalid; });
                var source=reader.read(0);
                double scale=Math.min(1d,512d/Math.max(w,h));
                var result=new BufferedImage(Math.max(1,(int)Math.round(w*scale)),
                        Math.max(1,(int)Math.round(h*scale)),BufferedImage.TYPE_INT_ARGB);
                var graphics=result.createGraphics();
                try {
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    graphics.drawImage(source,0,0,result.getWidth(),result.getHeight(),null);
                } finally { graphics.dispose(); }
                var bytes=new ByteArrayOutputStream();
                ImageIO.write(result,"png",bytes);
                return bytes.toByteArray();
            } finally { reader.dispose(); }
        } catch (IOException | IllegalArgumentException e) { throw invalid; }
    }

    /** 文件系统不参与 MySQL 事务。提交后回收旧文件，回滚时只清理本次创建的新文件。 */
    String save(byte[] content,String old) {
        String key=UUID.randomUUID().toString().replace("-","")+".png";
        try {
            Files.createDirectories(root);
            Path target=Files.createFile(path(key));
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int status) {
                    String obsolete=status==STATUS_COMMITTED ? old : status==STATUS_ROLLED_BACK ? key : null;
                    if (obsolete==null) return;
                    try { Files.deleteIfExists(path(obsolete)); }
                    catch (IOException | TaskError e) {
                        org.slf4j.LoggerFactory.getLogger(AvatarFiles.class).warn("头像回收失败，请核对孤立文件");
                    }
                }
            });
            Files.write(target,content);
            return key;
        } catch (IOException e) {
            throw new TaskError(503,"STORAGE_ERROR","头像存储不可用");
        }
    }

    byte[] read(String key) {
        Path file=path(key);
        if (!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)) throw TaskError.missing();
        try { return Files.readAllBytes(file); }
        catch (IOException e) { throw TaskError.missing(); }
    }
}
