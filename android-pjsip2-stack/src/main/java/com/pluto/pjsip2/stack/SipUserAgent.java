package com.pluto.pjsip2.stack;

import android.util.Log;

import org.pjsip.pjsua2.AccountConfig;
import org.pjsip.pjsua2.CodecInfo;
import org.pjsip.pjsua2.CodecInfoVector2;
import org.pjsip.pjsua2.ContainerNode;
import org.pjsip.pjsua2.Endpoint;
import org.pjsip.pjsua2.EpConfig;
import org.pjsip.pjsua2.IpChangeParam;
import org.pjsip.pjsua2.JsonDocument;
import org.pjsip.pjsua2.LogConfig;
import org.pjsip.pjsua2.LogEntry;
import org.pjsip.pjsua2.LogWriter;
import org.pjsip.pjsua2.MediaConfig;
import org.pjsip.pjsua2.SockOpt;
import org.pjsip.pjsua2.SockOptVector;
import org.pjsip.pjsua2.TransportConfig;
import org.pjsip.pjsua2.UaConfig;
import org.pjsip.pjsua2.VidCodecParam;
import org.pjsip.pjsua2.VideoDevInfo;
import org.pjsip.pjsua2.VideoDevInfoVector2;
import org.pjsip.pjsua2.pj_log_decoration;
import org.pjsip.pjsua2.pjmedia_srtp_use;
import org.pjsip.pjsua2.pjmedia_vid_dev_std_index;
import org.pjsip.pjsua2.pjsip_transport_type_e;
import org.pjsip.pjsua2.pjsua2;

import java.util.ArrayList;
import java.util.List;

public class SipUserAgent extends pjsua2 {

    private static final String TAG = SipUserAgent.class.getSimpleName();
    private static final boolean USE_TCP_TRANSPORT = false; // Set to true if you want to use TCP transport
    static class Logger extends LogWriter {
        @Override
        public void write(LogEntry entry) {
            Log.d(TAG, entry.getMsg());
        }
    }

    private static volatile SipUserAgent INSTANCE;
    public static SipUserAgent getInstance(SipStackObserver observer, String applicationDir, boolean own_worker_thread, int sip_port, boolean is_test) {
        if (INSTANCE == null) { // Is the plot of land empty?
            synchronized (SipUserAgent.class) {
                if (INSTANCE == null) {
                    // The 'Construction Crew'.
                    // Builds a new house on the empty plot.
                    INSTANCE = new SipUserAgent(observer, applicationDir, own_worker_thread, sip_port, is_test);
                }
            }
        }
        return INSTANCE; // Return the house that's on the plot.
    }

    public static synchronized void destroyInstance() {
        if (INSTANCE != null) { // Is there a house to demolish?
            // The 'Demolition Crew'.
            // Tears down the old house completely.
            INSTANCE.deInit();
            INSTANCE = null; // The plot of land is now empty and ready for a new house.
        }
    }


    private final Endpoint endpoint;
    public Endpoint getEndpoint() {
        return endpoint;
    }
    public String mySipUri;
    public EpConfig epConfig;
    public TransportConfig sipTpConfig;
    public final List<SipAccountConfig> accountConfigs = new ArrayList<>();
    public final List<SipAccount> accountList = new ArrayList<>();
    private SipStackObserver observer;
    private int transportUdpId = -1;
    private int transportTcpId = -1;
    private String applicationDir;
    private int SIP_PORT  = 5060;
    private boolean testCase = false;
    private int videoCaptureDevice = pjmedia_vid_dev_std_index.PJMEDIA_VID_DEFAULT_CAPTURE_DEV;
    public int getVideoCaptureDevice() {
        return videoCaptureDevice;
    }

    private Logger logWriter; // Logger를 멤버 변수로 추가

    private String getDeviceIPAddress() {
        try {
            java.util.Enumeration<java.net.NetworkInterface> interfaces = java.net.NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                java.net.NetworkInterface networkInterface = interfaces.nextElement();

                // Skip loopback and inactive interfaces
                if (networkInterface.isLoopback() || !networkInterface.isUp()) {
                    continue;
                }

                java.util.Enumeration<java.net.InetAddress> addresses = networkInterface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    java.net.InetAddress address = addresses.nextElement();

                    // Get IPv4 address (skip IPv6)
                    if (!address.isLoopbackAddress() && address instanceof java.net.Inet4Address) {
                        String hostAddress = address.getHostAddress();
                        Log.d(TAG, "Found IP address: " + hostAddress + " on interface: " + networkInterface.getName());
                        return hostAddress;
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting device IP address: " + e.getMessage());
        }
        return null;
    }

    private SipUserAgent(SipStackObserver observer, String applicationDir, boolean own_worker_thread, int sip_port, boolean is_test) {
        Log.d(TAG, "Creating SipUserAgent instance");
        endpoint = new Endpoint();
        try {
            endpoint.libCreate();
        } catch (Exception e) {
            throw new RuntimeException("Error creating PJSIP endpoint: " + e.getMessage());
        }

        this.observer = observer;
        this.applicationDir = applicationDir;
        this.testCase = is_test;

        SIP_PORT = sip_port;

        Log.d(TAG, "Initializing the library");

        epConfig = new EpConfig();
        /* Override log level setting */
        int LOG_LEVEL = 2;
        epConfig.getLogConfig().setLevel(LOG_LEVEL);
        epConfig.getLogConfig().setConsoleLevel(LOG_LEVEL);

        /* Set log config. */
        Log.d(TAG, "Setting log config");
        LogConfig log_cfg = epConfig.getLogConfig();
        logWriter = new Logger();
        log_cfg.setWriter(logWriter);
        log_cfg.setDecor(log_cfg.getDecor() &
                ~(pj_log_decoration.PJ_LOG_HAS_CR |
                        pj_log_decoration.PJ_LOG_HAS_NEWLINE));
        log_cfg.setLevel(LOG_LEVEL);

        /* Write log to file (just uncomment whenever needed) */
        //String log_path = android.os.Environment.getExternalStorageDirectory().toString();
        //log_cfg.setFilename(log_path + "/pjsip.log");

        /* Set ua config. */
        Log.d(TAG, "Setting UA config");
        UaConfig ua_cfg = epConfig.getUaConfig();
        ua_cfg.setUserAgent("Pluto Android " + endpoint.libVersion().getFull());

        /* STUN server. */
        //StringVector stun_servers = new StringVector();
        //stun_servers.add("stun.pjsip.org");
        //ua_cfg.setStunServer(stun_servers);

        /* No worker thread */
        if (own_worker_thread) {
            ua_cfg.setThreadCnt(0);
            ua_cfg.setMainThreadOnly(true);
        }

        /* adjust the jitter buffer */
        MediaConfig mediaConfig = epConfig.getMedConfig();
        mediaConfig.setJbInit(30);
        mediaConfig.setJbMinPre(20);
        mediaConfig.setJbMaxPre(60);
        mediaConfig.setJbMax(60);
        epConfig.setMedConfig(mediaConfig);

        /* Init endpoint */
        try {
            Log.d(TAG, "Initializing endpoint with config");
            endpoint.libInit(epConfig);
        } catch (Exception e) {
            return;
        }

        /* Create transports. */
        boolean udpTransportCreated = false;
        boolean tcpTransportCreated = false;
        boolean tlsTransportCreated = false;

        sipTpConfig = new TransportConfig();
        // Get the actual device IP address for proper binding
        String deviceIP = getDeviceIPAddress();
        Log.d(TAG, "Device IP address: " + deviceIP);
        /* Set 'default' values */
        Log.d(TAG, "Setting default port to " + SIP_PORT);
        sipTpConfig.setPort(SIP_PORT);

        if (deviceIP != null) {
            sipTpConfig.setPublicAddress(deviceIP);
            sipTpConfig.setBoundAddress(deviceIP);
        }

        try {
            transportUdpId = endpoint.transportCreate(pjsip_transport_type_e.PJSIP_TRANSPORT_UDP,
                    sipTpConfig);
            udpTransportCreated = true;
            Log.d(TAG, "Creating UDP transport on port " + SIP_PORT + " bound to " + deviceIP + "-> " + transportUdpId);
        } catch (Exception e) {
            Log.e(TAG, "Failed to create UDP transport: " + e.getMessage());
        }

        if (USE_TCP_TRANSPORT) {
            try {
                Log.d(TAG, "Creating TCP transport on port " + (SIP_PORT));
                // Create a separate transport config for TCP to avoid port conflicts
                TransportConfig tcpConfig = new TransportConfig();
                tcpConfig.setPort(SIP_PORT);
                if (deviceIP != null) {
                    tcpConfig.setPublicAddress(deviceIP);
                    tcpConfig.setBoundAddress(deviceIP);
                }
                transportTcpId = endpoint.transportCreate(pjsip_transport_type_e.PJSIP_TRANSPORT_TCP,
                        tcpConfig);
                tcpTransportCreated = true;
                Log.d(TAG, "TCP transport created successfully on " + deviceIP + ":" + SIP_PORT + "-> " + transportTcpId);
            } catch (Exception e) {
                Log.e(TAG, "Failed to create TCP transport: " + e.getMessage());
            }
        }

        /* Set SIP port back to default for JSON saved config */
        sipTpConfig.setPort(SIP_PORT);

        // 트랜스포트가 하나도 생성되지 않으면 이후 로직 중단
        if (!udpTransportCreated && !tcpTransportCreated && !tlsTransportCreated) {
            Log.e(TAG, "No SIP transport created. Initialization aborted.");
            return;
        }

        if (testCase) {
            /* Find colorbar generator video capture device */
            try {
                VideoDevInfoVector2 vidVector = endpoint.vidDevManager().enumDev2();
                for (int i = 0; i < vidVector.size(); i++) {
                    VideoDevInfo devInfo = vidVector.get(i);
                    if (devInfo.getName().equalsIgnoreCase("Colorbar generator"))
                    {
                        videoCaptureDevice = i;
                        break;
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to find colorbar generator: " + e.getMessage());
            }
        } else {
            /* Find default video capture device */
            try {
                VideoDevInfoVector2 vidVector = endpoint.vidDevManager().enumDev2();
                Log.d(TAG, "video devices: " + vidVector.size() + " devices");
                for (int i = 0; i < vidVector.size(); i++) {
                    VideoDevInfo devInfo = vidVector.get(i);
                    Log.d(TAG, "vid index=" + i + " name=" + devInfo.getName() +
                            " dir=" + devInfo.getDir() +
                            " driver=" + devInfo.getDriver());
                    if (devInfo.getName().contains("camera")) {
                        videoCaptureDevice = i; // use the last camera found
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to find default video capture device: " + e.getMessage());
            }
        }
        Log.d(TAG, "Use vid index=" + videoCaptureDevice +
                " as default capture device");

        /* Create accounts. -> this does not do anything */
//        for (int i = 0; i < accountConfigs.size(); i++) {
//            SipAccountConfig config = accountConfigs.get(i);
//
//            /* Customize account config */
//            config.accountConfig.getNatConfig().setIceEnabled(false);
//            config.accountConfig.getVideoConfig().setAutoTransmitOutgoing(true);
//            config.accountConfig.getVideoConfig().setAutoShowIncoming(true);
//
//            /* Enable SRTP optional mode and without requiring SIP TLS transport */
//            config.accountConfig.getMediaConfig().setSrtpUse(pjmedia_srtp_use.PJMEDIA_SRTP_OPTIONAL);
//            config.accountConfig.getMediaConfig().setSrtpSecureSignaling(0);
//            config.accountConfig.getVideoConfig().setDefaultCaptureDevice(videoCaptureDevice);
//            addAccount(config.accountConfig);
//        }

        /* Start the endpoint */
        try {
            endpoint.libStart();
            Log.d(TAG, "Starting endpoint with config");
        } catch (Exception e) {
            Log.e(TAG, "Failed to start endpoint: " + e.getMessage());
            return;
        }

        /* Also adjust encoding size in H264 to portrait 352x288 */
        try {
            CodecInfoVector2 codecs = endpoint.videoCodecEnum2();
            String codecId = "H264/";
            for (CodecInfo c : codecs) {
                if (c.getCodecId().startsWith(codecId)) {
                    Log.d(TAG, "Media Device: " + c.getDesc() + ", Driver: " + c.getCodecId());
                    codecId = c.getCodecId(); // get proper codec ID (
                }
            }

            VidCodecParam vcp = endpoint.getVideoCodecParam(codecId);
            vcp.getEncFmt().setWidth(352);
            vcp.getEncFmt().setHeight(288);
            endpoint.setVideoCodecParam(codecId, vcp);
        } catch (Exception e) {
            Log.e(TAG, "Failed to set H264 codec size: " + e.getMessage());
        }
    }

    public void handleNetworkChange()   {
        try {
            IpChangeParam ipChangeParam = new IpChangeParam();
            ipChangeParam.setShutdownTransport(true);
            endpoint.handleIpChange(ipChangeParam);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void deInit()
    {
        Log.d(TAG, "Deinitializing the library");

        // STEP 1: Hang Up Any Existing Calls

        // 로그 라이터 정리
//        if (logWriter != null) {
//            try {
//                epConfig.getLogConfig().setWriter(null);
//                logWriter = null;
//            } catch (Exception e) {
//                Log.e(TAG, "Failed to clear log writer: " + e.getMessage());
//            }
//        }

        /* Save config - SIGSEGV */
        //saveConfig(applicationDir + "/pjsip_config.json");

        // STEP 2: Delete Accounts
        for (SipAccount account : accountList) {
            try {
                account.delete();
                account = null;
            } catch (Exception e) {
                Log.e(TAG, "Failed to delete account: " + e.getMessage());
            }
        }
        accountList.clear();

        // STEP 3: Explicitly Shut Down the Video Subsystem (THE FIX)
//        try {
//            Log.d(TAG, "Explicitly shutting down video subsystem...");
//            // This forces all video resources, including codec memory pools, to be released.
//            endpoint.vidDevManager().delete();
//            endpoint.audDevManager().delete();
//        } catch (Exception e) {
//            Log.e(TAG, "Error during vidDestroy()", e);
//        }

        /* Delete endpoint */
        try {
            endpoint.libDestroy();
        } catch (Exception e) {
            Log.e(TAG, "Failed to destroy endpoint: " + e.getMessage());
        }
    }

    public void addAccount(AccountConfig cfg)
    {
        if (cfg == null) {
            Log.e(TAG, "AccountConfig is null, cannot add account");
            return;
        }
        if(accountList.contains(cfg)) {
            Log.e(TAG, "Account already exists, skipping addition");
            return;
        }
        //remove all accounts - only one account supported for now
        for(SipAccount acc : accountList) {
            acc.delete();
        }
        accountList.clear();

        SipAccount acc = new SipAccount(cfg, endpoint);
        try {
            cfg.getNatConfig().setIceEnabled(false);
            /* Enable SRTP optional mode and without requiring SIP TLS transport */
            cfg.getMediaConfig().setSrtpUse(pjmedia_srtp_use.PJMEDIA_SRTP_OPTIONAL);
            cfg.getMediaConfig().setSrtpSecureSignaling(0);
            /* video configuration */
            cfg.getVideoConfig().setAutoTransmitOutgoing(true);
            cfg.getVideoConfig().setAutoShowIncoming(true);
            cfg.getVideoConfig().setRateControlBandwidth(2000*1024); // 2Mbps
            cfg.getVideoConfig().setRateControlMethod(2);
            cfg.getVideoConfig().setDefaultCaptureDevice(videoCaptureDevice);
            cfg.getVideoConfig().setStartKeyframeInterval(30); // 30 frames

            /* session expires - do not use this... SIGABRT */
//            cfg.getCallConfig().setTimerMinSESec(60); // 1 minute
//            cfg.getCallConfig().setTimerSessExpiresSec(600); // 10 minutes

            acc.create(cfg);
            if(this.observer != null)
                acc.setCallStackObserver(this.observer);
        } catch (Exception e) {
            Log.e(TAG, "Failed to create account: " + e.getMessage());
            return;
        }

        accountList.add(acc);
        Log.d(TAG, "New Account added");
    }

    public void removeAccount(SipAccount acc)
    {
        accountList.remove(acc);
    }

    private void loadConfig(String filename)
    {
        JsonDocument json = new JsonDocument();

        try {
            /* Load file */
            json.loadFile(filename);
            ContainerNode root = json.getRootContainer();
            /* Read endpoint config */
            epConfig.readObject(root);
            /* Read transport config */
            ContainerNode tp_node = root.readContainer("SipTransport");
            sipTpConfig.readObject(tp_node);

            /* Read account configs */
            accountConfigs.clear();
            ContainerNode accountsNode = root.readArray("accounts");
            while (accountsNode.hasUnread()) {
                SipAccountConfig accountConfig = new SipAccountConfig();
                accountConfig.readObject(accountsNode);
                accountConfigs.add(accountConfig);
            }
        } catch (Exception e) {
            System.out.println(e);
        }

        /* Force delete json now, as I found that Java somehow destroys it
         * after lib has been destroyed and from non-registered thread.
         */
        json.delete();
    }

    private void buildAccConfigs()
    {
        /* Sync accCfgs from accList */
        accountConfigs.clear();
        for(SipAccount account : accountList) {
            SipAccountConfig config = new SipAccountConfig();
            config.accountConfig = account.getAccountConfig();
            accountConfigs.add(config);
        }
    }

    private void saveConfig(String filename)
    {
        JsonDocument json = new JsonDocument();

        try {
            /* Write endpoint config */
            json.writeObject(epConfig);

            /* Write transport config */
            ContainerNode transportNode = json.writeNewContainer("SipTransport");
            sipTpConfig.writeObject(transportNode);

            /* Write account configs */
            buildAccConfigs();
            ContainerNode accountNode = json.writeNewArray("accounts");
            for(SipAccountConfig config : accountConfigs) {
                config.writeObject(accountNode);
            }

            /* Save file */
            json.saveFile(filename);
        } catch (Exception e) {
            Log.e(TAG, "Error saving config: " + e.getMessage());
        }

        /* Force delete json now, as I found that Java somehow destroys it
         * after lib has been destroyed and from non-registered thread.
         */
        json.delete();
    }
}
