package com.Notes;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;

public class BluetoothService {
    private static final String TAG = "BluetoothService";
    private static final UUID MY_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private BluetoothAdapter bluetoothAdapter;
    private ConnectThread connectThread;
    private ConnectedThread connectedThread;
    private Handler handler;
    private Context context;
    private boolean isConnected = false;
    private OnDeviceFoundListener deviceFoundListener;
    private BroadcastReceiver discoveryReceiver;
    private BroadcastReceiver pairingReceiver;
    private BroadcastReceiver stateReceiver;
    private ArrayList<BluetoothDevice> discoveredDevices = new ArrayList<>();
    private boolean isScanning = false;

    public interface OnDeviceFoundListener {
        void onDeviceFound(BluetoothDevice device);
        void onDiscoveryFinished();
        void onDevicePaired(BluetoothDevice device);
        void onBluetoothStateChanged(boolean isEnabled);
    }

    public BluetoothService(Context context) {
        this.context = context;
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        handler = new Handler(Looper.getMainLooper());
        registerReceivers();
    }

    public void setOnDeviceFoundListener(OnDeviceFoundListener listener) {
        this.deviceFoundListener = listener;
    }

    private void registerReceivers() {
        // Discovery receiver
        discoveryReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                    BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                    if (device != null && device.getName() != null) {
                        boolean exists = false;
                        for (BluetoothDevice d : discoveredDevices) {
                            if (d.getAddress().equals(device.getAddress())) {
                                exists = true;
                                break;
                            }
                        }
                        if (!exists) {
                            discoveredDevices.add(device);
                            Log.d(TAG, "Device found: " + device.getName() + " - " + device.getAddress());
                            if (deviceFoundListener != null) {
                                deviceFoundListener.onDeviceFound(device);
                            }
                        }
                    }
                } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                    isScanning = false;
                    Log.d(TAG, "Discovery finished");
                    if (deviceFoundListener != null) {
                        deviceFoundListener.onDiscoveryFinished();
                    }
                }
            }
        };

        // Pairing receiver
        pairingReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(action)) {
                    BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                    if (device != null) {
                        int bondState = device.getBondState();
                        if (bondState == BluetoothDevice.BOND_BONDED) {
                            Log.d(TAG, "Paired with: " + device.getName());
                            handler.post(() -> {
                                Toast.makeText(context, "✅ Paired with: " + device.getName(), Toast.LENGTH_SHORT).show();
                                if (deviceFoundListener != null) {
                                    deviceFoundListener.onDevicePaired(device);
                                }
                            });
                        } else if (bondState == BluetoothDevice.BOND_NONE) {
                            Log.d(TAG, "Pairing failed or cancelled");
                            handler.post(() -> {
                                Toast.makeText(context, "Pairing failed or cancelled", Toast.LENGTH_SHORT).show();
                            });
                        } else if (bondState == BluetoothDevice.BOND_BONDING) {
                            Log.d(TAG, "Pairing in progress...");
                            handler.post(() -> {
                                Toast.makeText(context, "Pairing in progress...", Toast.LENGTH_SHORT).show();
                            });
                        }
                    }
                }
            }
        };

        // Bluetooth state receiver
        stateReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)) {
                    int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);
                    if (state == BluetoothAdapter.STATE_ON) {
                        Log.d(TAG, "Bluetooth turned ON");
                        if (deviceFoundListener != null) {
                            deviceFoundListener.onBluetoothStateChanged(true);
                        }
                    } else if (state == BluetoothAdapter.STATE_OFF) {
                        Log.d(TAG, "Bluetooth turned OFF");
                        if (deviceFoundListener != null) {
                            deviceFoundListener.onBluetoothStateChanged(false);
                        }
                    }
                }
            }
        };

        IntentFilter discoveryFilter = new IntentFilter();
        discoveryFilter.addAction(BluetoothDevice.ACTION_FOUND);
        discoveryFilter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        context.registerReceiver(discoveryReceiver, discoveryFilter);

        IntentFilter pairingFilter = new IntentFilter();
        pairingFilter.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        context.registerReceiver(pairingReceiver, pairingFilter);

        IntentFilter stateFilter = new IntentFilter();
        stateFilter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        context.registerReceiver(stateReceiver, stateFilter);
    }

    public boolean isBluetoothEnabled() {
        return bluetoothAdapter != null && bluetoothAdapter.isEnabled();
    }

    public void enableBluetooth() {
        if (bluetoothAdapter == null) {
            handler.post(() -> Toast.makeText(context, "Bluetooth not supported", Toast.LENGTH_SHORT).show());
            return;
        }
        if (!bluetoothAdapter.isEnabled()) {
            Intent enableIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            enableIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(enableIntent);
        }
    }

    public void disableBluetooth() {
        if (bluetoothAdapter != null && bluetoothAdapter.isEnabled()) {
            bluetoothAdapter.disable();
            handler.post(() -> Toast.makeText(context, "Bluetooth turned off", Toast.LENGTH_SHORT).show());
        }
    }

    // ============ FIXED startDiscovery() ============
    public void startDiscovery() {
        if (bluetoothAdapter == null) {
            handler.post(() -> Toast.makeText(context, "Bluetooth not supported", Toast.LENGTH_SHORT).show());
            return;
        }
        if (!bluetoothAdapter.isEnabled()) {
            handler.post(() -> Toast.makeText(context, "Please enable Bluetooth first", Toast.LENGTH_SHORT).show());
            return;
        }

        // ⭐ FIX: Check for BLUETOOTH_SCAN permission on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN)
                    != PackageManager.PERMISSION_GRANTED) {
                handler.post(() -> Toast.makeText(context, "BLUETOOTH_SCAN permission required. Please grant permission.", Toast.LENGTH_LONG).show());
                return;
            }
        }

        // Clear previous devices
        discoveredDevices.clear();

        // Cancel any ongoing discovery
        if (bluetoothAdapter.isDiscovering()) {
            bluetoothAdapter.cancelDiscovery();
        }

        // Add already paired devices
        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
        if (pairedDevices.size() > 0) {
            Log.d(TAG, "Found " + pairedDevices.size() + " paired devices");
            for (BluetoothDevice device : pairedDevices) {
                discoveredDevices.add(device);
                if (deviceFoundListener != null) {
                    deviceFoundListener.onDeviceFound(device);
                }
            }
        }

        // Start discovery for new devices
        isScanning = true;
        handler.post(() -> Toast.makeText(context, "Scanning for devices...", Toast.LENGTH_SHORT).show());

        boolean started = bluetoothAdapter.startDiscovery();
        if (!started) {
            isScanning = false;
            handler.post(() -> Toast.makeText(context, "Failed to start scanning. Make sure Bluetooth is on and permissions are granted.", Toast.LENGTH_LONG).show());
        } else {
            Log.d(TAG, "Discovery started successfully");
        }
    }

    public void stopDiscovery() {
        if (bluetoothAdapter != null && bluetoothAdapter.isDiscovering()) {
            bluetoothAdapter.cancelDiscovery();
            isScanning = false;
            handler.post(() -> Toast.makeText(context, "⏹ Scan stopped", Toast.LENGTH_SHORT).show());
        }
    }

    public boolean isScanning() {
        return isScanning;
    }

    public void pairDevice(BluetoothDevice device) {
        if (device == null) {
            handler.post(() -> Toast.makeText(context, "Invalid device", Toast.LENGTH_SHORT).show());
            return;
        }

        // ⭐ FIX: Check for BLUETOOTH_CONNECT permission on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                    != PackageManager.PERMISSION_GRANTED) {
                handler.post(() -> Toast.makeText(context, "BLUETOOTH_CONNECT permission required", Toast.LENGTH_LONG).show());
                return;
            }
        }

        if (device.getBondState() == BluetoothDevice.BOND_BONDED) {
            handler.post(() -> Toast.makeText(context, "Already paired with " + device.getName(), Toast.LENGTH_SHORT).show());
            return;
        }

        try {
            // Method 1: Using createBond via reflection (works on most devices)
            Method method = device.getClass().getMethod("createBond", (Class[]) null);
            boolean success = (boolean) method.invoke(device, (Object[]) null);
            if (success) {
                handler.post(() -> Toast.makeText(context, "Pairing with " + device.getName() + "...", Toast.LENGTH_SHORT).show());
            } else {
                // Method 2: Using setPairingConfirmation (alternative)
                try {
                    Method setPairingMethod = device.getClass().getMethod("setPairingConfirmation", boolean.class);
                    setPairingMethod.invoke(device, true);
                    handler.post(() -> Toast.makeText(context, "Pairing with " + device.getName() + "...", Toast.LENGTH_SHORT).show());
                } catch (Exception e2) {
                    handler.post(() -> Toast.makeText(context, "Failed to initiate pairing", Toast.LENGTH_SHORT).show());
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Pairing error", e);
            handler.post(() -> Toast.makeText(context, "Failed to pair: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }

    public void unpairDevice(BluetoothDevice device) {
        if (device == null) return;

        // ⭐ FIX: Check for BLUETOOTH_CONNECT permission on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                    != PackageManager.PERMISSION_GRANTED) {
                handler.post(() -> Toast.makeText(context, "BLUETOOTH_CONNECT permission required", Toast.LENGTH_LONG).show());
                return;
            }
        }

        try {
            Method method = device.getClass().getMethod("removeBond", (Class[]) null);
            boolean success = (boolean) method.invoke(device, (Object[]) null);
            if (success) {
                handler.post(() -> Toast.makeText(context, "Unpaired from " + device.getName(), Toast.LENGTH_SHORT).show());
                discoveredDevices.remove(device);
            }
        } catch (Exception e) {
            Log.e(TAG, "Unpairing error", e);
            handler.post(() -> Toast.makeText(context, "Failed to unpair", Toast.LENGTH_SHORT).show());
        }
    }

    public void connectToDevice(BluetoothDevice device) {
        if (device == null) {
            handler.post(() -> Toast.makeText(context, "Invalid device", Toast.LENGTH_SHORT).show());
            return;
        }

        // ⭐ FIX: Check for BLUETOOTH_CONNECT permission on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                    != PackageManager.PERMISSION_GRANTED) {
                handler.post(() -> Toast.makeText(context, "BLUETOOTH_CONNECT permission required", Toast.LENGTH_LONG).show());
                return;
            }
        }

        if (connectThread != null) {
            connectThread.cancel();
            connectThread = null;
        }
        connectThread = new ConnectThread(device);
        connectThread.start();
    }

    public void disconnect() {
        if (connectedThread != null) {
            connectedThread.cancel();
            connectedThread = null;
        }
        if (connectThread != null) {
            connectThread.cancel();
            connectThread = null;
        }
        isConnected = false;
        handler.post(() -> Toast.makeText(context, "Disconnected", Toast.LENGTH_SHORT).show());
    }

    public boolean isConnected() {
        return isConnected;
    }

    public ArrayList<BluetoothDevice> getDiscoveredDevices() {
        return discoveredDevices;
    }

    public BluetoothAdapter getBluetoothAdapter() {
        return bluetoothAdapter;
    }

    public void cleanup() {
        try {
            stopDiscovery();
            disconnect();
            if (discoveryReceiver != null) {
                context.unregisterReceiver(discoveryReceiver);
                discoveryReceiver = null;
            }
            if (pairingReceiver != null) {
                context.unregisterReceiver(pairingReceiver);
                pairingReceiver = null;
            }
            if (stateReceiver != null) {
                context.unregisterReceiver(stateReceiver);
                stateReceiver = null;
            }
        } catch (Exception e) {
            Log.e(TAG, "Cleanup error", e);
        }
    }

    private class ConnectThread extends Thread {
        private final BluetoothSocket socket;
        private final BluetoothDevice device;

        public ConnectThread(BluetoothDevice device) {
            this.device = device;
            BluetoothSocket tmp = null;
            try {
                tmp = device.createRfcommSocketToServiceRecord(MY_UUID);
            } catch (IOException e) {
                Log.e(TAG, "Socket creation failed", e);
            }
            socket = tmp;
        }

        public void run() {
            if (bluetoothAdapter != null) {
                bluetoothAdapter.cancelDiscovery();
            }
            try {
                if (socket != null) {
                    socket.connect();
                    handler.post(() -> {
                        Toast.makeText(context, "Connected to: " + device.getName(), Toast.LENGTH_SHORT).show();
                        isConnected = true;
                    });
                    connectedThread = new ConnectedThread(socket);
                    connectedThread.start();
                }
            } catch (IOException connectException) {
                Log.e(TAG, "Connection failed", connectException);
                try {
                    if (socket != null) {
                        socket.close();
                    }
                } catch (IOException closeException) {
                    Log.e(TAG, "Socket close failed", closeException);
                }
                handler.post(() -> Toast.makeText(context, "Connection failed", Toast.LENGTH_SHORT).show());
            }
        }

        public void cancel() {
            try {
                if (socket != null) {
                    socket.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "Cancel error", e);
            }
        }
    }

    private class ConnectedThread extends Thread {
        private final BluetoothSocket socket;
        private final InputStream inputStream;
        private final OutputStream outputStream;

        public ConnectedThread(BluetoothSocket socket) {
            this.socket = socket;
            InputStream tmpIn = null;
            OutputStream tmpOut = null;
            try {
                tmpIn = socket.getInputStream();
                tmpOut = socket.getOutputStream();
            } catch (IOException e) {
                Log.e(TAG, "Stream creation failed", e);
            }
            inputStream = tmpIn;
            outputStream = tmpOut;
        }

        public void run() {
            byte[] buffer = new byte[1024];
            int bytes;
            while (true) {
                try {
                    bytes = inputStream.read(buffer);
                    if (bytes > 0) {
                        // Handle incoming data if needed
                    }
                } catch (IOException e) {
                    Log.e(TAG, "Read error", e);
                    break;
                }
            }
        }

        public void write(byte[] bytes) {
            try {
                outputStream.write(bytes);
            } catch (IOException e) {
                Log.e(TAG, "Write error", e);
            }
        }

        public void cancel() {
            try {
                if (socket != null) {
                    socket.close();
                }
                isConnected = false;
            } catch (IOException e) {
                Log.e(TAG, "Cancel error", e);
            }
        }
    }

    public void write(byte[] data) {
        if (connectedThread != null) {
            connectedThread.write(data);
        }
    }
}