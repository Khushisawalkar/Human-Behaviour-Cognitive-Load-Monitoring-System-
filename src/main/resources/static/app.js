document.addEventListener('DOMContentLoaded', () => {
    
    // UI Elements
    const trackingToggle = document.getElementById('trackingToggle');
    const trackingStatusText = document.getElementById('trackingStatusText');
    const trackingPulse = document.getElementById('trackingPulse');
    const workbox = document.getElementById('workbox');
    const statusMessage = document.getElementById('statusMessage');
    const refreshBtn = document.getElementById('refreshBtn');
    
    // Live Stats Elements
    const liveWpmEl = document.getElementById('liveWpm');
    const liveErrorRateEl = document.getElementById('liveErrorRate');
    const liveMouseScoreEl = document.getElementById('liveMouseScore');

    // Tracking State
    let isTracking = false;
    let syncIntervalId = null;

    // Metrics Collectors (Reset every sync interval)
    let sessionState = {
        keystrokes: 0,
        backspaces: 0,
        mouseDistance: 0,
        startTime: null,
        lastMousePos: null
    };

    // --- Tracking Logic --- //

    const resetSessionState = () => {
        sessionState = {
            keystrokes: 0,
            backspaces: 0,
            mouseDistance: 0,
            startTime: Date.now(),
            lastMousePos: null
        };
    };

    const handleKeyDown = (e) => {
        if (!isTracking) return;
        
        // Count valid typing characters (rough approximation for WPM)
        if (e.key.length === 1 || e.key === 'Enter') {
            sessionState.keystrokes++;
        }
        
        // Count errors (backspaces or deletes)
        if (e.key === 'Backspace' || e.key === 'Delete') {
            sessionState.backspaces++;
        }

        updateLiveUI();
    };

    const handleMouseMove = (e) => {
        if (!isTracking) return;

        if (sessionState.lastMousePos) {
            const dx = e.clientX - sessionState.lastMousePos.x;
            const dy = e.clientY - sessionState.lastMousePos.y;
            const distance = Math.sqrt(dx * dx + dy * dy);
            sessionState.mouseDistance += distance;
        }
        
        sessionState.lastMousePos = { x: e.clientX, y: e.clientY };
        
        // Throttle UI update for mouse to avoid performance hit
        if (Math.random() < 0.1) updateLiveUI(); 
    };

    // --- Calculations --- //

    const calculateCurrentMetrics = () => {
        const elapsedMinutes = (Date.now() - sessionState.startTime) / 60000;
        
        // WPM: Assume 5 characters per word
        let wpm = 0;
        if (elapsedMinutes > 0) {
            const words = sessionState.keystrokes / 5;
            wpm = words / elapsedMinutes;
        }

        // Error Rate %
        let errorRate = 0;
        const totalKeys = sessionState.keystrokes + sessionState.backspaces;
        if (totalKeys > 0) {
            errorRate = (sessionState.backspaces / totalKeys) * 100;
        }

        // Mouse Movement Score (Normalized distance per second)
        const elapsedSeconds = (Date.now() - sessionState.startTime) / 1000;
        let mouseScore = 0;
        if (elapsedSeconds > 0) {
            // Rough heuristic: map raw pixels/sec to a 0-100 score
            const pixelsPerSec = sessionState.mouseDistance / elapsedSeconds;
            mouseScore = Math.min(100, pixelsPerSec / 20); 
        }

        return {
            wpm: Math.round(wpm),
            errorRate: Math.round(errorRate),
            mouseScore: Math.round(mouseScore)
        };
    };

    const updateLiveUI = () => {
        if (!isTracking) return;
        const metrics = calculateCurrentMetrics();
        liveWpmEl.textContent = metrics.wpm;
        liveErrorRateEl.textContent = `${metrics.errorRate}%`;
        liveMouseScoreEl.textContent = metrics.mouseScore;
    };

    // --- Sync Logic --- //

    const syncDataToServer = async () => {
        const userId = document.getElementById('userId').value || 'anonymous-user';
        const metrics = calculateCurrentMetrics();
        
        // Only sync if there was actual activity
        if (sessionState.keystrokes === 0 && sessionState.mouseDistance === 0) {
            return; // Skip empty payload
        }

        const payload = {
            userId: userId,
            typingSpeedWpm: parseFloat(metrics.wpm),
            errorRatePercentage: parseFloat(metrics.errorRate),
            mouseMovementScore: parseFloat(metrics.mouseScore),
            interactionDurationMs: Date.now() - sessionState.startTime
        };

        try {
            const response = await fetch('/api/v1/metrics/ingest', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });

            if (response.ok) {
                statusMessage.textContent = `Data synced at ${new Date().toLocaleTimeString()}`;
                statusMessage.className = 'status-msg status-success';
                // Refresh dashboard immediately
                fetchDashboardData(userId);
            } else {
                throw new Error('Sync failed');
            }
        } catch (error) {
            statusMessage.textContent = 'Sync failed. Backend unreachable.';
            statusMessage.className = 'status-msg status-error';
        } finally {
            // Reset state for next interval
            resetSessionState();
            updateLiveUI();
        }
    };

    // --- Toggle Tracking --- //

    trackingToggle.addEventListener('change', (e) => {
        isTracking = e.target.checked;
        
        if (isTracking) {
            trackingStatusText.textContent = 'On';
            trackingStatusText.style.color = 'var(--success-color)';
            trackingPulse.classList.remove('hidden');
            
            // Start listening
            document.addEventListener('keydown', handleKeyDown);
            document.addEventListener('mousemove', handleMouseMove);
            
            resetSessionState();
            
            // Start sync loop (every 10 seconds)
            syncIntervalId = setInterval(syncDataToServer, 10000);
            
            statusMessage.textContent = 'Tracking started. Start typing in the testing area.';
            statusMessage.className = 'status-msg';
            
            workbox.focus();
        } else {
            trackingStatusText.textContent = 'Off';
            trackingStatusText.style.color = 'var(--text-secondary)';
            trackingPulse.classList.add('hidden');
            
            // Stop listening
            document.removeEventListener('keydown', handleKeyDown);
            document.removeEventListener('mousemove', handleMouseMove);
            
            if (syncIntervalId) clearInterval(syncIntervalId);
            
            // Final sync for this session
            syncDataToServer();
            
            statusMessage.textContent = 'Tracking stopped.';
            statusMessage.className = 'status-msg';
            
            liveWpmEl.textContent = '0';
            liveErrorRateEl.textContent = '0%';
            liveMouseScoreEl.textContent = '0';
        }
    });

    // --- Dashboard Fetching --- //

    const fetchDashboardData = async (userId) => {
        try {
            refreshBtn.classList.add('spin-animation');
            const response = await fetch(`/api/v1/metrics/${userId}`);
            
            if (response.status === 204) {
                updateDashboardUI([]);
                return;
            }
            if (!response.ok) throw new Error('Failed to fetch data');
            
            const data = await response.json();
            updateDashboardUI(data);
        } catch (error) {
            console.error('Error fetching dashboard:', error);
        } finally {
            setTimeout(() => refreshBtn.classList.remove('spin-animation'), 500);
        }
    };

    const updateDashboardUI = (data) => {
        const tbody = document.getElementById('metricsBody');
        const latestScoreEl = document.getElementById('latestScore');
        const latestFatigueEl = document.getElementById('latestFatigue');

        if (!data || data.length === 0) {
            tbody.innerHTML = `<tr class="empty-row"><td colspan="3">No data recorded yet. Enable tracking to begin.</td></tr>`;
            latestScoreEl.textContent = '--';
            latestScoreEl.className = 'metric-val';
            latestFatigueEl.textContent = '--';
            latestFatigueEl.className = 'metric-val';
            return;
        }

        const latest = data[0];
        
        latestScoreEl.textContent = latest.cognitiveLoadScore.toFixed(1);
        latestFatigueEl.textContent = latest.fatigueLevel;
        
        let colorClass = 'low';
        if (latest.fatigueLevel === 'MODERATE') colorClass = 'moderate';
        if (latest.fatigueLevel === 'HIGH') colorClass = 'high';
        
        latestScoreEl.className = `metric-val ${colorClass}`;
        latestFatigueEl.className = `metric-val ${colorClass}`;

        tbody.innerHTML = '';
        data.slice(0, 10).forEach(item => {
            const row = document.createElement('tr');
            const date = new Date(item.timestamp);
            const timeStr = date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second:'2-digit' });
            
            let rowColor = 'low';
            if (item.fatigueLevel === 'MODERATE') rowColor = 'moderate';
            if (item.fatigueLevel === 'HIGH') rowColor = 'high';

            row.innerHTML = `
                <td>${timeStr}</td>
                <td><strong>${item.cognitiveLoadScore.toFixed(1)}</strong></td>
                <td><span class="badge ${rowColor}">${item.fatigueLevel}</span></td>
            `;
            tbody.appendChild(row);
        });
    };

    refreshBtn.addEventListener('click', () => {
        const userId = document.getElementById('userId').value;
        if (userId) fetchDashboardData(userId);
    });

    const initialUser = document.getElementById('userId').value;
    fetchDashboardData(initialUser);
});
