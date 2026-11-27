package cn.bingerz.flipble.peripheral;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import cn.bingerz.flipble.exception.BLEException;
import cn.bingerz.flipble.peripheral.callback.IndicateCallback;
import cn.bingerz.flipble.peripheral.callback.NotifyCallback;
import cn.bingerz.flipble.peripheral.callback.ReadCallback;
import cn.bingerz.flipble.peripheral.callback.WriteCallback;
import cn.bingerz.flipble.scanner.ScanDevice;

public class PeripheralBehaviorTest {

    @Test
    public void delayConfigsKeepDefaultsAndClampNegativeValuesToZero() {
        Peripheral peripheral = new Peripheral((ScanDevice) null);

        assertEquals(600L, peripheral.getDelayNotifyConnectEventTime());
        assertEquals(600L, peripheral.getDelayDiscoverServiceTime());
        assertEquals(500L, peripheral.getDelayNextCommandTime());

        peripheral.setDelayNotifyConnectEventTime(50L);
        peripheral.setDelayDiscoverServiceTime(120L);
        peripheral.setDelayNextCommandTime(30L);
        assertEquals(50L, peripheral.getDelayNotifyConnectEventTime());
        assertEquals(120L, peripheral.getDelayDiscoverServiceTime());
        assertEquals(30L, peripheral.getDelayNextCommandTime());

        peripheral.setDelayNotifyConnectEventTime(-10L);
        peripheral.setDelayDiscoverServiceTime(-5L);
        peripheral.setDelayNextCommandTime(-1L);
        assertEquals(0L, peripheral.getDelayNotifyConnectEventTime());
        assertEquals(0L, peripheral.getDelayDiscoverServiceTime());
        assertEquals(0L, peripheral.getDelayNextCommandTime());
    }

    @Test
    public void busyStateUsesAtomicBooleanAndSchedulesWithConfiguredDelay() throws Exception {
        Peripheral peripheral = new Peripheral((ScanDevice) null);
        AtomicInteger scheduledCount = new AtomicInteger();
        AtomicLong lastDelayMs = new AtomicLong(-1L);
        peripheral.setNextCommandSchedulerForTest((task, delayMs) -> {
            scheduledCount.incrementAndGet();
            lastDelayMs.set(delayMs);
        });
        peripheral.setDelayNextCommandTime(40L);

        assertFalse(peripheral.isBusyState());
        peripheral.setBusyState();
        assertTrue(peripheral.isBusyState());
        peripheral.resetBusyState();
        assertFalse(peripheral.isBusyState());
        assertEquals(1, scheduledCount.get());
        assertEquals(40L, lastDelayMs.get());

        // Concurrent toggling must never throw or deadlock.
        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch latch = new CountDownLatch(40);
        for (int i = 0; i < 40; i++) {
            final int idx = i;
            pool.execute(() -> {
                if (idx % 2 == 0) {
                    peripheral.setBusyState();
                } else {
                    peripheral.resetBusyState();
                }
                latch.countDown();
            });
        }
        assertTrue(latch.await(3, TimeUnit.SECONDS));
        pool.shutdownNow();
    }

    @Test
    public void overwritingOrRemovingWriteCallbackCancelsPreviousTimeout() {
        Peripheral peripheral = new Peripheral((ScanDevice) null);
        RecordingController firstController = new RecordingController(peripheral);
        RecordingController secondController = new RecordingController(peripheral);

        WriteCallback first = emptyWriteCallback();
        first.setPeripheralConnector(firstController);
        WriteCallback second = emptyWriteCallback();
        second.setPeripheralConnector(secondController);

        String uuid = "8e0c0001-1d68-fb92-bf61-48377421680e";
        peripheral.addWriteCallback(uuid, first);
        assertEquals(0, firstController.writeCancelled);

        // Overwriting same UUID cancels the superseded write's timeout immediately.
        peripheral.addWriteCallback(uuid, second);
        assertEquals(1, firstController.writeCancelled);
        assertEquals(0, secondController.writeCancelled);

        // Removing the active UUID cancels its timeout too.
        peripheral.removeWriteCallback(uuid);
        assertEquals(1, secondController.writeCancelled);
    }

    @Test
    public void clearCharacterCallbackCancelsAllPendingOperationTimeouts() {
        Peripheral peripheral = new Peripheral((ScanDevice) null);
        RecordingController notifyCtrl = new RecordingController(peripheral);
        RecordingController indicateCtrl = new RecordingController(peripheral);
        RecordingController writeCtrl = new RecordingController(peripheral);
        RecordingController readCtrl = new RecordingController(peripheral);

        NotifyCallback notifyCb = new NotifyCallback() {
            @Override public void onNotifySuccess() {}
            @Override public void onNotifyFailure(BLEException exception) {}
            @Override public void onCharacteristicChanged(byte[] data) {}
        };
        notifyCb.setPeripheralConnector(notifyCtrl);

        IndicateCallback indicateCb = new IndicateCallback() {
            @Override public void onIndicateSuccess() {}
            @Override public void onIndicateFailure(BLEException exception) {}
            @Override public void onCharacteristicChanged(byte[] data) {}
        };
        indicateCb.setPeripheralConnector(indicateCtrl);

        WriteCallback writeCb = emptyWriteCallback();
        writeCb.setPeripheralConnector(writeCtrl);

        ReadCallback readCb = new ReadCallback() {
            @Override public void onReadSuccess(byte[] data) {}
            @Override public void onReadFailure(BLEException exception) {}
        };
        readCb.setPeripheralConnector(readCtrl);

        peripheral.addNotifyCallback("u1", notifyCb);
        peripheral.addIndicateCallback("u2", indicateCb);
        peripheral.addWriteCallback("u3", writeCb);
        peripheral.addReadCallback("u4", readCb);

        peripheral.clearCharacterCallback();

        assertEquals(1, notifyCtrl.notifyCancelled);
        assertEquals(1, indicateCtrl.indicateCancelled);
        assertEquals(1, writeCtrl.writeCancelled);
        assertEquals(1, readCtrl.readCancelled);
    }

    @Test
    public void retryableConnectStatusIncludes62And133And147() {
        assertTrue(Peripheral.isRetryableConnectStatus(0x3E));  // 62
        assertTrue(Peripheral.isRetryableConnectStatus(0x85));  // 133
        assertTrue(Peripheral.isRetryableConnectStatus(0x93));  // 147
        assertFalse(Peripheral.isRetryableConnectStatus(0));
        assertFalse(Peripheral.isRetryableConnectStatus(8));
        assertFalse(Peripheral.isRetryableConnectStatus(19));
        assertFalse(Peripheral.isRetryableConnectStatus(257));
    }

    private static WriteCallback emptyWriteCallback() {
        return new WriteCallback() {
            @Override public void onWriteSuccess() {}
            @Override public void onWriteFailure(BLEException exception) {}
        };
    }

    private static final class RecordingController extends PeripheralController {
        int notifyCancelled;
        int indicateCancelled;
        int writeCancelled;
        int readCancelled;

        RecordingController(Peripheral peripheral) {
            super(peripheral, null);
        }

        @Override public void notifyMsgInit() { notifyCancelled++; }
        @Override public void indicateMsgInit() { indicateCancelled++; }
        @Override public void writeMsgInit() { writeCancelled++; }
        @Override public void readMsgInit() { readCancelled++; }
    }
}
