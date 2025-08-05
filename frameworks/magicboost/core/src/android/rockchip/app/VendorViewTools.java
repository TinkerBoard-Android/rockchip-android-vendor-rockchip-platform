package android.rockchip.app;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import android.app.NotificationManager;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;

/**
 * @hide
 */
public class VendorViewTools {
    private static final String[] scrollableViews = { "listview", "abslistview", "adapterview", "recyclerview",
            "scrollview", "pagedview", "gridview", "webview" };

    public static boolean isScrollableView(ViewGroup viewGroup) {
        int childCount = viewGroup.getChildCount();
        for (int i = childCount - 1; i >= 0; i--) {
            View childView = viewGroup.getChildAt(i);
            if (childView.getVisibility() != View.VISIBLE
                    || !childView.getLocalVisibleRect(new Rect())
                    || !childView.isAttachedToWindow()) {
                continue;
            }
            if (childView instanceof ViewGroup) {
                ViewGroup childViewGroup = (ViewGroup) childView;
                Class clazz = childViewGroup.getClass();
                for (int j = 0; j < 3; j++) {
                    String classNamepath = clazz.getName().toLowerCase();
                    int index = classNamepath.lastIndexOf(".");
                    String className = classNamepath.substring(index + 1);
                    if (Arrays.asList(scrollableViews).contains(className)) {
                        return true;
                    } else if (className.equals("viewgroup")) {
                        break;
                    }
                    clazz = clazz.getSuperclass();
                }
                if (isScrollableView((ViewGroup) childView)) {
                    return true;
                }
            }
        }
        return false;
    }

}