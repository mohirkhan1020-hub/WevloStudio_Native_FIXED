package com.wevlo.studio.ui.fragments;

import android.os.Bundle;
import android.view.*;
import android.widget.Toast;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import com.wevlo.studio.databinding.FragmentSettingsBinding;
import com.wevlo.studio.utils.WevloPrefs;

public class SettingsFragment extends Fragment {
    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        FragmentSettingsBinding b = FragmentSettingsBinding.inflate(i, c, false);
        WevloPrefs prefs = new WevloPrefs(requireContext());

        b.etSetGhUser.setText(prefs.getGhUser());
        b.etSetGhToken.setText(prefs.getGhToken());
        b.etSetGhRepo.setText(prefs.getActiveRepo());
        b.etSetVerName.setText(prefs.getVersionName());
        b.etSetVerCode.setText(String.valueOf(prefs.getVersionCode()));
        b.swSetTheme.setChecked(prefs.isDarkTheme());

        b.swSetTheme.setOnCheckedChangeListener((btn, dark) -> {
            prefs.setDarkTheme(dark);
            requireActivity().recreate();
        });

        b.btnSetSaveAll.setOnClickListener(v -> {
            prefs.setGhUser(b.etSetGhUser.getText().toString().trim());
            prefs.setGhToken(b.etSetGhToken.getText().toString().trim());
            prefs.setActiveRepo(b.etSetGhRepo.getText().toString().trim());
            prefs.setVersionName(b.etSetVerName.getText().toString().trim());
            try { prefs.setVersionCode(Integer.parseInt(b.etSetVerCode.getText().toString().trim())); } catch (Exception ignored) {}
            Toast.makeText(getContext(), "Wevlo Studio Settings Saved!", Toast.LENGTH_SHORT).show();
        });
        return b.getRoot();
    }
}
