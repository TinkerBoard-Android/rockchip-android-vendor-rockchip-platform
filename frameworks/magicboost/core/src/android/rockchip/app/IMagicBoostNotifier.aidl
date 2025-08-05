package android.rockchip.app;

import android.rockchip.app.PlfEventData;

/**
 * @hide
 */
@RequiresNoPermission
oneway interface IMagicBoostNotifier {
    void reportEvent(in PlfEventData eventData);
    void reportNativeEvent(String eventName, int data1, int data2, int data3, int data4);
}
