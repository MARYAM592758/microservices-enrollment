package com.demo.frontend;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.awt.Desktop;
import java.net.URI;
import java.util.Locale;

@Component
public class BrowserLauncher {

    @Value("${app.frontend.url:http://localhost:8084}")
    private String frontendUrl;

    @Value("${app.browser.open:true}")
    private boolean openBrowser;

    @EventListener(ApplicationReadyEvent.class)
    public void openBrowser() {
        if (!openBrowser) {
            return;
        }

        Thread launcher = new Thread(this::openBrowserSafely, "browser-launcher");
        launcher.setDaemon(true);
        launcher.start();
    }

    private void openBrowserSafely() {
        try {
            Thread.sleep(1200);

            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(frontendUrl));
                return;
            }
        } catch (Exception ignored) {
            // Continue to the OS-specific fallback below.
        }

        try {
            openWithOperatingSystem();
        } catch (Exception ignored) {
            // The application must keep running even if the browser cannot be opened.
        }
    }

    private void openWithOperatingSystem() throws Exception {
        String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);

        if (osName.contains("win")) {
            new ProcessBuilder("cmd", "/c", "start", "", frontendUrl).start();
            return;
        }

        if (osName.contains("mac")) {
            new ProcessBuilder("open", frontendUrl).start();
            return;
        }

        new ProcessBuilder("xdg-open", frontendUrl).start();
    }
}
