// 时间工具类
// 提供获取当前时间的功能，用于回答用户关于时间的问题
package org.acme.tool;

import dev.langchain4j.agent.tool.Tool;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 时间工具类
 * 提供获取当前系统时间和日期的功能
 */
@ApplicationScoped
public class TimeTool {

    private static final Logger LOG = Logger.getLogger(TimeTool.class);

    /**
     * 获取当前时间
     * @return 当前时间的字符串表示，格式为 "yyyy-MM-dd HH:mm:ss"
     */
    @Tool("获取当前日期和时间，格式为 yyyy-MM-dd HH:mm:ss")
    public String getCurrentTime() {
        LOG.info("TimeTool 被调用，正在获取当前时间");
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String result = now.format(formatter);
        LOG.info("TimeTool 获取时间成功: " + result);
        return result;
    }
}
