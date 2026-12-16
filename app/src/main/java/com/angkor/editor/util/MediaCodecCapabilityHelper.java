package com.angkor.editor.util;

import android.media.MediaCodecInfo;
import android.media.MediaCodecList;

public class MediaCodecCapabilityHelper {

    public static boolean isVideoConfigSupported(String mimeType, int width, int height, int fps) {
        try {
            MediaCodecList list = new MediaCodecList(MediaCodecList.ALL_CODECS);
            MediaCodecInfo[] infos = list.getCodecInfos();
            for (int i = 0; i < infos.length; i++) {
                MediaCodecInfo info = infos[i];
                if (!info.isEncoder()) {
                    continue;
                }
                String[] types = info.getSupportedTypes();
                for (int j = 0; j < types.length; j++) {
                    if (types[j].equalsIgnoreCase(mimeType)) {
                        MediaCodecInfo.CodecCapabilities caps = info.getCapabilitiesForType(types[j]);
                        MediaCodecInfo.VideoCapabilities vc = caps.getVideoCapabilities();
                        if (vc != null && vc.areSizeAndRateSupported(width, height, (double) fps)) {
                            return true;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public static String describeDeviceSupport(String mimeType) {
        boolean p1080_60 = isVideoConfigSupported(mimeType, 1920, 1080, 60);
        boolean uhd4k_30 = isVideoConfigSupported(mimeType, 3840, 2160, 30);
        boolean uhd4k_60 = isVideoConfigSupported(mimeType, 3840, 2160, 60);
        boolean uhd4k_120 = isVideoConfigSupported(mimeType, 3840, 2160, 120);
        return "1080p60: " + (p1080_60 ? "YES" : "NO")
                + " | 4K30: " + (uhd4k_30 ? "YES" : "NO")
                + " | 4K60: " + (uhd4k_60 ? "YES" : "NO")
                + " | 4K120: " + (uhd4k_120 ? "YES" : "NO");
    }
}
