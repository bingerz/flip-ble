package cn.bingerz.flipble.scanner;

import android.annotation.TargetApi;
import android.bluetooth.BluetoothDevice;
import android.os.Build;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import cn.bingerz.flipble.scanner.lescanner.LeScanCallback;
import cn.bingerz.flipble.utils.EasyLog;

/**
 * @author hanson
 */
@TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
public abstract class ScannerPresenter implements LeScanCallback {

    private boolean mAllowDuplicates = false;
    private final Map<String, ScanDevice> mScanDeviceMap = new LinkedHashMap<>();

    public void setAllowDuplicates(boolean isAllowDup) {
        mAllowDuplicates = isAllowDup;
    }

    @Override
    public void onLeScan(BluetoothDevice device, int rssi, byte[] scanRecord) {
        next(device, rssi, scanRecord);
    }

    @Override
    public void onLeScanFailed(int errorCode) {
        onScanFailed(errorCode);
    }

    private void next(BluetoothDevice device, int rssi, byte[] scanRecord) {
        if (device == null) {
            EasyLog.e("Scanner:onLeScan next device is null");
            return;
        }
        String address = device.getAddress();
        if (address == null) {
            return;
        }
        boolean alreadyFound = mScanDeviceMap.containsKey(address);
        if (mAllowDuplicates || !alreadyFound) {
            if (!alreadyFound) {
                try {
                    EasyLog.v("Device detected Name=%s  Mac=%s  Rssi=%d ",
                            device.getName(), address, rssi);
                } catch (SecurityException e) {
                    EasyLog.e(e, "GetName Security Exception, Need BLUETOOTH_SCAN permission.");
                }
            }
            dispatchScanDevice(address, new ScanDevice(device, rssi, scanRecord));
        }
    }

    boolean recordAndShouldDispatchForTest(String address, ScanDevice scanDevice) {
        if (address == null) {
            return false;
        }
        boolean alreadyFound = mScanDeviceMap.containsKey(address);
        if (mAllowDuplicates || !alreadyFound) {
            dispatchScanDevice(address, scanDevice);
            return true;
        }
        return false;
    }

    private void dispatchScanDevice(String address, ScanDevice scanDevice) {
        mScanDeviceMap.put(address, scanDevice);
        onScanning(scanDevice);
    }

    int getCachedDeviceCountForTest() {
        return mScanDeviceMap.size();
    }

    public final void notifyScanStarted() {
        mScanDeviceMap.clear();
        onScanStarted();
    }

    public final void notifyScanStopped() {
        onScanFinished(new ArrayList<>(mScanDeviceMap.values()));
    }

    public abstract void onScanStarted();

    public abstract void onScanning(ScanDevice device);

    public abstract void onScanFinished(List<ScanDevice> scanDevices);

    public abstract void onScanFailed(int errorCode);

}
