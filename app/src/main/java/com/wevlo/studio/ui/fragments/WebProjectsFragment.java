package com.wevlo.studio.ui.fragments;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import com.wevlo.studio.databinding.FragmentWebProjectsBinding;

public class WebProjectsFragment extends Fragment {
    @SuppressLint("SetJavaScriptEnabled")
    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        FragmentWebProjectsBinding b = FragmentWebProjectsBinding.inflate(i, c, false);
        b.wvLive.getSettings().setJavaScriptEnabled(true);
        b.wvLive.loadDataWithBaseURL(null, b.etWebHtml.getText().toString(), "text/html", "UTF-8", null);
        b.btnWebPreview.setOnClickListener(v -> b.wvLive.loadDataWithBaseURL(null, b.etWebHtml.getText().toString(), "text/html", "UTF-8", null));
        return b.getRoot();
    }
}
