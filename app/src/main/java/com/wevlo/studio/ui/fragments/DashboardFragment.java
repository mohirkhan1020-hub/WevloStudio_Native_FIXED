package com.wevlo.studio.ui.fragments;

import android.os.Bundle;
import android.view.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import com.wevlo.studio.MainActivity;
import com.wevlo.studio.R;
import com.wevlo.studio.databinding.FragmentDashboardBinding;
import com.wevlo.studio.utils.WevloPrefs;

public class DashboardFragment extends Fragment {
    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        FragmentDashboardBinding b = FragmentDashboardBinding.inflate(i, c, false);
        WevloPrefs prefs = new WevloPrefs(requireContext());

        b.tvDashRepo.setText("Target Repository: " + prefs.getGhUser() + "/" + prefs.getActiveRepo());
        b.tvDashVersion.setText("Version: v" + prefs.getVersionName() + " (Code #" + prefs.getVersionCode() + ") • Auto-increments on update");

        View.OnClickListener goIde = v -> ((MainActivity) requireActivity()).switchTab(R.id.nav_github_ide);
        b.btnDashOpenIde.setOnClickListener(goIde);
        b.btnDashImportZip.setOnClickListener(goIde);
        b.btnFwJava.setOnClickListener(goIde);
        b.btnFwFlutter.setOnClickListener(goIde);
        b.btnFwPython.setOnClickListener(goIde);
        return b.getRoot();
    }
}
