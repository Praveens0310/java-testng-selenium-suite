package com.praveen.crypto.config;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.File;
import java.io.IOException;
import java.net.Socket;
import java.net.URI;

/**
 * Creates headless Chrome drivers for the UI tests.
 *
 * Sandbox notes (local only, not part of the product under test):
 * - The Chrome binary is the Playwright-managed "Chrome for Testing" build
 *   when present, otherwise the system Chromium; override with CHROME_BIN.
 *   Selenium Manager downloads the matching ChromeDriver automatically.
 * - Egress goes through an authenticated proxy. Chromium does not send
 *   pre-emptive Proxy-Authorization (and neither does the JVM's HTTP
 *   client), so when the local CONNECT forwarder (tools/local_proxy.py)
 *   is listening on 127.0.0.1:18080 the driver is pointed at it; the
 *   forwarder adds the Proxy-Authorization header from https_proxy.
 *   Otherwise the proxy from the https_proxy env var is used directly.
 * - Egress TLS is intercepted with a custom CA in this sandbox, so
 *   --ignore-certificate-errors is passed. The suite tests the dashboard
 *   DOM, not TLS.
 * - Paths use $HOME (not user.home): the Surefire fork runs with
 *   user.home=/root while the caches live under /home/hatch.
 */
public final class DriverFactory {

    private DriverFactory() {
    }

    static String homeDir() {
        String home = System.getenv("HOME");
        return (home != null && !home.isBlank()) ? home : System.getProperty("user.home");
    }

    public static String chromeBinary() {
        String[] candidates = {
                System.getenv("CHROME_BIN"),
                homeDir() + "/.cache/ms-playwright/chromium-1255/chrome-linux64/chrome",
                "/opt/meta-chromium/chrome",
                "/usr/bin/google-chrome",
                "/usr/bin/chromium"
        };
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank() && new File(candidate).canExecute()) {
                return candidate;
            }
        }
        throw new IllegalStateException(
                "No Chrome/Chromium binary found. Set CHROME_BIN to a Chrome executable.");
    }

    /** Proxy URL to hand to Chrome, or null for a direct connection. */
    public static String proxyUrl() {
        if (isListening("127.0.0.1", 18080)) {
            return "http://127.0.0.1:18080";
        }
        String envProxy = System.getenv("https_proxy");
        if (envProxy == null || envProxy.isBlank()) {
            envProxy = System.getenv("HTTPS_PROXY");
        }
        if (envProxy != null && !envProxy.isBlank()) {
            try {
                URI uri = URI.create(envProxy);
                return "http://" + uri.getHost() + ":" + uri.getPort();
            } catch (IllegalArgumentException ignored) {
                // fall through to direct
            }
        }
        return null;
    }

    private static boolean isListening(String host, int port) {
        try (Socket s = new Socket(host, port)) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static WebDriver newDriver(int width, int height) {
        ChromeOptions options = new ChromeOptions();
        options.setBinary(chromeBinary());
        options.addArguments("--headless=new");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-gpu");
        options.addArguments("--ignore-certificate-errors");
        options.addArguments("--window-size=" + width + "," + height);
        String proxy = proxyUrl();
        if (proxy != null) {
            options.addArguments("--proxy-server=" + proxy);
        }
        WebDriver driver = new ChromeDriver(options);
        driver.manage().window().setSize(new org.openqa.selenium.Dimension(width, height));
        return driver;
    }

    /** Quits the driver (ChromeDriver stops its own driver server). */
    public static void quit(WebDriver driver) {
        if (driver != null) {
            driver.quit();
        }
    }

    public static WebDriver newDesktopDriver() {
        return newDriver(1280, 800);
    }

    public static WebDriver newMobileDriver() {
        return newDriver(390, 844);
    }
}
