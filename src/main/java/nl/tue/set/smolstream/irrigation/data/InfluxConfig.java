package nl.tue.set.smolstream.irrigation.data;

import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.Map;
import java.util.Properties;

public class InfluxConfig {

    @SuppressWarnings("unchecked")
    public static Properties loadSecrets() {
        Yaml yaml = new Yaml();
        try (InputStream in = InfluxConfig.class.getClassLoader().getResourceAsStream("config.yml")) {
            if (in == null) {
                throw new IllegalStateException("config.yml not found on classpath (src/main/resources/)");
            }
            Map<String, Object> map = yaml.load(in);

            Properties p = new Properties();
            p.setProperty("url",    map.get("url").toString());
            p.setProperty("token",  map.get("token").toString());
            p.setProperty("org",    map.get("org").toString());
            p.setProperty("bucket", map.get("bucket").toString());
            return p;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load config.yml", e);
        }
    }
}
