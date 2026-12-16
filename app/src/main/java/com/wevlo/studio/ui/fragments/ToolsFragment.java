package com.wevlo.studio.ui.fragments;

import android.os.Bundle;
import android.util.Base64;
import android.view.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import com.wevlo.studio.databinding.FragmentToolsBinding;
import java.nio.charset.StandardCharsets;

public class ToolsFragment extends Fragment {
    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        FragmentToolsBinding b = FragmentToolsBinding.inflate(i, c, false);
        b.btnToolEncode.setOnClickListener(v -> {
            String raw = b.etToolIn.getText().toString();
            String b64 = Base64.encodeToString(raw.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
            b.etToolOut.setText("<!-- Protected by Wevlo -->\n<script>document.write(atob('" + b64 + "'));</script>");
        });
        return b.getRoot();
    }
}
