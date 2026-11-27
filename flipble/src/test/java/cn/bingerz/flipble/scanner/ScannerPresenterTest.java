package cn.bingerz.flipble.scanner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class ScannerPresenterTest {

    @Test
    public void duplicateScansStayBoundedByUniqueMacCount() {
        RecordingPresenter presenter = new RecordingPresenter();
        presenter.setAllowDuplicates(true);
        presenter.notifyScanStarted();

        for (int i = 0; i < 100; i++) {
            assertTrue(presenter.recordAndShouldDispatchForTest("AA:BB:CC:DD:EE:01", null));
            assertTrue(presenter.recordAndShouldDispatchForTest("AA:BB:CC:DD:EE:02", null));
        }

        assertEquals(200, presenter.scanningCount);
        assertEquals(2, presenter.getCachedDeviceCountForTest());

        presenter.notifyScanStopped();
        assertEquals(2, presenter.finishedCount);
    }

    @Test
    public void nonDuplicateModeDispatchesEachMacOnce() {
        RecordingPresenter presenter = new RecordingPresenter();
        presenter.setAllowDuplicates(false);
        presenter.notifyScanStarted();

        assertTrue(presenter.recordAndShouldDispatchForTest("AA:BB:CC:DD:EE:01", null));
        assertFalse(presenter.recordAndShouldDispatchForTest("AA:BB:CC:DD:EE:01", null));
        assertTrue(presenter.recordAndShouldDispatchForTest("AA:BB:CC:DD:EE:02", null));

        assertEquals(2, presenter.scanningCount);
        assertEquals(2, presenter.getCachedDeviceCountForTest());
    }

    private static final class RecordingPresenter extends ScannerPresenter {
        int scanningCount = 0;
        int finishedCount = -1;

        @Override public void onScanStarted() {}
        @Override public void onScanning(ScanDevice device) {
            scanningCount++;
        }
        @Override public void onScanFinished(List<ScanDevice> scanDevices) {
            finishedCount = scanDevices.size();
        }
        @Override public void onScanFailed(int errorCode) {}
    }
}
