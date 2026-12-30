package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;

import com.journeyapps.barcodescanner.CaptureActivity;

public class QrScannerActivity extends CaptureActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int pad = (int) (12 * getResources().getDisplayMetrics().density);

        Button btnQuayLai = new Button(this);
        btnQuayLai.setText("Quay lại");
        btnQuayLai.setBackgroundColor(Color.parseColor("#CC000000"));
        btnQuayLai.setTextColor(Color.WHITE);
        btnQuayLai.setElevation(20f);
        FrameLayout.LayoutParams lpBack = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START
        );
        lpBack.setMargins(pad, pad + 36, pad, pad);
        btnQuayLai.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });
        addContentView(btnQuayLai, lpBack);
        btnQuayLai.bringToFront();
    }
}
