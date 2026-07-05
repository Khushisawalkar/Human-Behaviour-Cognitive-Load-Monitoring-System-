package com.cognitiveload.monitoring.service;

import com.cognitiveload.monitoring.model.BehaviorData;
import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;
import com.github.kwhat.jnativehook.mouse.NativeMouseEvent;
import com.github.kwhat.jnativehook.mouse.NativeMouseMotionListener;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.logging.Level;
import java.util.logging.Logger;

@Slf4j
@Service
@RequiredArgsConstructor
public class SystemActivityTrackerService implements NativeKeyListener, NativeMouseMotionListener {

    private final CognitiveLoadProcessingService processingService;

    // Tracker state
    private int keystrokes = 0;
    private int backspaces = 0;
    private double mouseDistance = 0;
    
    private int lastMouseX = -1;
    private int lastMouseY = -1;
    
    private long intervalStartTime = System.currentTimeMillis();
    
    // Configurable simulated user for the desktop agent
    private final String DESKTOP_USER_ID = "desktop-user";

    @PostConstruct
    public void initHooks() {
        try {
            // Disable JNativeHook's very verbose default logging
            Logger logger = Logger.getLogger(GlobalScreen.class.getPackage().getName());
            logger.setLevel(Level.WARNING);
            logger.setUseParentHandlers(false);

            GlobalScreen.registerNativeHook();
            GlobalScreen.addNativeKeyListener(this);
            GlobalScreen.addNativeMouseMotionListener(this);
            log.info("System-wide OS activity tracking initialized via JNativeHook.");
        } catch (NativeHookException ex) {
            log.error("There was a problem registering the native hook.", ex);
        }
    }

    @PreDestroy
    public void destroyHooks() {
        try {
            GlobalScreen.unregisterNativeHook();
            log.info("System-wide OS activity tracking shut down.");
        } catch (NativeHookException ex) {
            log.error("Error unregistering native hook", ex);
        }
    }

    // --- Key Events ---
    @Override
    public void nativeKeyPressed(NativeKeyEvent e) {
        if (e.getKeyCode() == NativeKeyEvent.VC_BACKSPACE || e.getKeyCode() == NativeKeyEvent.VC_DELETE) {
            backspaces++;
        } else {
            // Count any other key press as a keystroke towards WPM
            keystrokes++;
        }
    }
    
    @Override
    public void nativeKeyReleased(NativeKeyEvent e) { /* unused */ }

    @Override
    public void nativeKeyTyped(NativeKeyEvent e) { /* unused */ }

    // --- Mouse Events ---
    @Override
    public void nativeMouseMoved(NativeMouseEvent e) {
        trackMouseDistance(e.getX(), e.getY());
    }

    @Override
    public void nativeMouseDragged(NativeMouseEvent e) {
        trackMouseDistance(e.getX(), e.getY());
    }
    
    private synchronized void trackMouseDistance(int currentX, int currentY) {
        if (lastMouseX != -1 && lastMouseY != -1) {
            double dx = currentX - lastMouseX;
            double dy = currentY - lastMouseY;
            mouseDistance += Math.sqrt(dx * dx + dy * dy);
        }
        lastMouseX = currentX;
        lastMouseY = currentY;
    }

    // --- Aggregation & Processing ---
    // Runs every 10 seconds
    @Scheduled(fixedRate = 10000)
    public synchronized void aggregateAndProcess() {
        long currentTime = System.currentTimeMillis();
        long elapsedMs = currentTime - intervalStartTime;
        double elapsedMinutes = elapsedMs / 60000.0;
        double elapsedSeconds = elapsedMs / 1000.0;

        // Only process if there was actual activity to avoid spamming the DB
        if (keystrokes == 0 && backspaces == 0 && mouseDistance == 0) {
            intervalStartTime = currentTime;
            return;
        }

        // Calculate WPM (5 chars = 1 word roughly)
        double wpm = 0;
        if (elapsedMinutes > 0) {
            wpm = (keystrokes / 5.0) / elapsedMinutes;
        }

        // Calculate Error Rate %
        double errorRate = 0;
        int totalKeys = keystrokes + backspaces;
        if (totalKeys > 0) {
            errorRate = ((double) backspaces / totalKeys) * 100.0;
        }

        // Calculate Mouse Movement Score (pixels per second mapped to 0-100)
        double mouseScore = 0;
        if (elapsedSeconds > 0) {
            double pixelsPerSec = mouseDistance / elapsedSeconds;
            mouseScore = Math.min(100.0, pixelsPerSec / 20.0);
        }

        // Build Data Object
        BehaviorData data = new BehaviorData();
        data.setUserId(DESKTOP_USER_ID);
        data.setTimestamp(LocalDateTime.now());
        data.setTypingSpeedWpm(wpm);
        data.setErrorRatePercentage(errorRate);
        data.setMouseMovementScore(mouseScore);
        data.setInteractionDurationMs(elapsedMs);

        // Save and Compute via Service
        processingService.processBehaviorData(data);
        log.info("System Activity processed -> WPM: {}, Errors: {}%, MouseScore: {}", 
                 Math.round(wpm), Math.round(errorRate), Math.round(mouseScore));

        // Reset state for next interval
        keystrokes = 0;
        backspaces = 0;
        mouseDistance = 0;
        intervalStartTime = currentTime;
    }
}
