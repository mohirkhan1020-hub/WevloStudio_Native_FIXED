package com.wevlo.studio.ui.fragments;

import android.os.Bundle;
import android.os.Environment;
import android.util.Base64;
import android.view.*;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.wevlo.studio.databinding.FragmentGithubIdeBinding;
import com.wevlo.studio.network.GitHubClient;
import com.wevlo.studio.utils.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GitHubIdeFragment extends Fragment {
    private FragmentGithubIdeBinding b;
    private WevloPrefs prefs;
    private Map<String, byte[]> pendingZipFiles;

    private final ActivityResultLauncher<String[]> zipLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                try {
                    pendingZipFiles = GitHubAtomicDeployer.readZipEntries(requireContext(), uri);
                    showSmartZipStrategyDialog();
                } catch (Exception e) {
                    Toast.makeText(getContext(), "ZIP read failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String[]> keystoreImportLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                try (InputStream is = requireContext().getContentResolver().openInputStream(uri);
                     ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                    byte[] buf = new byte[4096];
                    int r;
                    while ((r = is.read(buf)) != -1) baos.write(buf, 0, r);
                    prefs.setCustomKeystoreB64(Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP));
                    appendLog("✓ Imported custom Keystore (.jks)! Will be synced on next deploy.");
                } catch (Exception e) {
                    Toast.makeText(getContext(), "Keystore import error", Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentGithubIdeBinding.inflate(i, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        prefs = new WevloPrefs(requireContext());
        b.etIdeEditor.setText(WevloFrameworkGenerator.buildStarterFiles("java", "Wevlo App", "com.wevlo.app", prefs.getVersionCode(), prefs.getVersionName()).get("app/src/main/java/com/wevlo/app/MainActivity.java"));
        appendLog("[Wevlo Engine] Ready • Repo: " + prefs.getGhUser() + "/" + prefs.getActiveRepo() + " • v" + prefs.getVersionName() + " (#" + prefs.getVersionCode() + ")");

        for (String sym : new String[]{"{", "}", "(", ")", ";", "=", "\"", "@Override", "public ", "void "}) {
            TextView tv = new TextView(requireContext());
            tv.setText(sym);
            tv.setTextColor(0xFFA78BFA);
            tv.setPadding(22, 4, 22, 4);
            tv.setOnClickListener(click -> {
                int pos = Math.max(b.etIdeEditor.getSelectionStart(), 0);
                if (b.etIdeEditor.getText() != null) b.etIdeEditor.getText().insert(pos, sym);
            });
            b.ideSymbols.addView(tv);
        }

        b.btnIdeSmartZip.setOnClickListener(x -> zipLauncher.launch(new String[]{"application/zip", "*/*"}));
        b.btnIdeNewRepo.setOnClickListener(x -> showNewMultiLangRepoDialog());
        b.btnIdeKeystore.setOnClickListener(x -> showKeystoreManagerDialog());
        b.btnIdeRunBuild.setOnClickListener(x -> dispatchCloudApkBuild());
        b.btnCheckCiRun.setOnClickListener(x -> checkLatestWorkflowStatus());
    }

    // Smart ZIP Modal: Update Existing App vs Clean Repo & Fresh Push (Preserves Keystore)
    private void showSmartZipStrategyDialog() {
        String[] options = {
                "1. Update Existing App (Recommended — keeps Keystore & bumps versionCode, no uninstall needed)",
                "2. Clean Repo & Fresh Push (Wipes old code while preserving .github/ & keystore/wevlo_release.jks)"
        };
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Import & Deploy Strategy (" + pendingZipFiles.size() + " files)")
                .setItems(options, (d, which) -> {
                    boolean cleanWipe = (which == 1);
                    if (!cleanWipe) prefs.bumpVersionForInPlaceUpdate();
                    deployToGitHub(pendingZipFiles, cleanWipe);
                }).show();
    }

    private void deployToGitHub(Map<String, byte[]> filesMap, boolean cleanWipe) {
        String token = prefs.getGhToken();
        String owner = prefs.getGhUser();
        String repo = prefs.getActiveRepo();
        if (token.isEmpty() || owner.isEmpty()) {
            appendLog("[Error] Set GitHub Username & Token in Settings tab first!");
            return;
        }
        GitHubAtomicDeployer.deployAtomic(
                token, owner, repo, prefs.getBranch(),
                filesMap, cleanWipe, prefs.getVersionCode(), prefs.getVersionName(),
                prefs.getCustomKeystoreB64(),
                new GitHubAtomicDeployer.DeployCallback() {
                    @Override public void onProgress(String log) { if (isAdded()) requireActivity().runOnUiThread(() -> appendLog(log)); }
                    @Override public void onSuccess(String msg) { if (isAdded()) requireActivity().runOnUiThread(() -> appendLog("🎉 " + msg)); }
                    @Override public void onError(String err) { if (isAdded()) requireActivity().runOnUiThread(() -> appendLog("❌ " + err)); }
                }
        );
    }

    // Create New Multi-Language App Repo (Java, Kotlin, Flutter, Capacitor, Python)
    private void showNewMultiLangRepoDialog() {
        LinearLayout ll = new LinearLayout(requireContext());
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(40, 20, 40, 10);

        EditText repoEt = new EditText(requireContext()); repoEt.setHint("Repository Name (e.g. my-wevlo-app)");
        EditText pkgEt = new EditText(requireContext()); pkgEt.setText("com.wevlo.myapp");
        Spinner fwSp = new Spinner(requireContext());
        fwSp.setAdapter(new ArrayAdapter<String>(requireContext(), android.R.layout.simple_spinner_dropdown_item, new String[]{"java", "kotlin", "flutter", "capacitor", "python"}));

        ll.addView(repoEt); ll.addView(pkgEt); ll.addView(fwSp);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Create Multi-Language Android Repo")
                .setView(ll)
                .setPositiveButton("Create & Push Starter", (d, w) -> {
                    String rName = repoEt.getText().toString().trim().replace(" ", "-");
                    String fw = fwSp.getSelectedItem().toString();
                    String pkg = pkgEt.getText().toString().trim();
                    if (rName.isEmpty() || prefs.getGhToken().isEmpty()) return;

                    Map<String, Object> body = new HashMap<>();
                    body.put("name", rName);
                    body.put("auto_init", true);
                    GitHubClient.getApi().createRepo("Bearer " + prefs.getGhToken(), body).enqueue(new Callback<Map<String, Object>>() {
                        @Override public void onResponse(@NonNull Call<Map<String, Object>> c, @NonNull Response<Map<String, Object>> res) {
                            if (res.isSuccessful()) {
                                prefs.setActiveRepo(rName);
                                Map<String, String> starter = WevloFrameworkGenerator.buildStarterFiles(fw, rName, pkg, 1, "1.0.0");
                                Map<String, byte[]> byteMap = new LinkedHashMap<>();
                                for (Map.Entry<String, String> e : starter.entrySet()) {
                                    byteMap.put(e.getKey(), e.getValue().getBytes(StandardCharsets.UTF_8));
                                }
                                deployToGitHub(byteMap, false);
                            }
                        }
                        @Override public void onFailure(@NonNull Call<Map<String, Object>> c, @NonNull Throwable t) {}
                    });
                }).setNegativeButton("Cancel", null).show();
    }

    // Keystore Backup & Import Modal
    private void showKeystoreManagerDialog() {
        String[] actions = {"⬇ Download Keystore (.jks) from GitHub", "⬆ Import Existing Keystore (.jks)"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("App Signing Keystore (wevlokey)")
                .setItems(actions, (d, which) -> {
                    if (which == 0) downloadKeystoreFromGitHub();
                    else keystoreImportLauncher.launch(new String[]{"*/*"});
                }).show();
    }

    private void downloadKeystoreFromGitHub() {
        String auth = "Bearer " + prefs.getGhToken();
        GitHubClient.getApi().getFile(auth, prefs.getGhUser(), prefs.getActiveRepo(), "keystore/wevlo_release.jks", prefs.getBranch())
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override public void onResponse(@NonNull Call<Map<String, Object>> c, @NonNull Response<Map<String, Object>> res) {
                        if (res.isSuccessful() && res.body() != null) {
                            try {
                                String cleanB64 = String.valueOf(res.body().get("content")).replace("\n", "");
                                byte[] bytes = Base64.decode(cleanB64, Base64.DEFAULT);
                                File out = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), prefs.getActiveRepo() + "-release-key.jks");
                                try (FileOutputStream fos = new FileOutputStream(out)) { fos.write(bytes); }
                                appendLog("✓ Saved real Keystore to: " + out.getAbsolutePath());
                            } catch (Exception e) { appendLog("Save error: " + e.getMessage()); }
                        } else {
                            appendLog("Keystore not generated yet on GitHub. Run Build APK once.");
                        }
                    }
                    @Override public void onFailure(@NonNull Call<Map<String, Object>> c, @NonNull Throwable t) {}
                });
    }

    private void dispatchCloudApkBuild() {
        String auth = "Bearer " + prefs.getGhToken();
        Map<String, Object> body = new HashMap<>();
        body.put("ref", prefs.getBranch());
        appendLog("Dispatching build-apk.yml on " + prefs.getGhUser() + "/" + prefs.getActiveRepo() + "...");
        GitHubClient.getApi().dispatchWorkflow(auth, prefs.getGhUser(), prefs.getActiveRepo(), "build-apk.yml", body)
                .enqueue(new Callback<Void>() {
                    @Override public void onResponse(@NonNull Call<Void> c, @NonNull Response<Void> r) {
                        appendLog(r.isSuccessful() ? "✓ Cloud APK Build triggered! Tap '↻ Status' in 20s." : "Dispatch HTTP " + r.code());
                    }
                    @Override public void onFailure(@NonNull Call<Void> c, @NonNull Throwable t) {}
                });
    }

    private void checkLatestWorkflowStatus() {
        String auth = "Bearer " + prefs.getGhToken();
        GitHubClient.getApi().getLatestRun(auth, prefs.getGhUser(), prefs.getActiveRepo())
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override public void onResponse(@NonNull Call<Map<String, Object>> c, @NonNull Response<Map<String, Object>> res) {
                        if (!isAdded() || !res.isSuccessful() || res.body() == null) return;
                        List<?> runs = (List<?>) res.body().get("workflow_runs");
                        if (runs != null && !runs.isEmpty()) {
                            Map<?, ?> run = (Map<?, ?>) runs.get(0);
                            appendLog("[CI Run] Status: " + run.get("status") + " | Conclusion: " + run.get("conclusion"));
                        }
                    }
                    @Override public void onFailure(@NonNull Call<Map<String, Object>> c, @NonNull Throwable t) {}
                });
    }

    private void appendLog(String line) {
        b.tvTerminalLogs.append(line + "\n");
        b.scrollTerminal.post(() -> b.scrollTerminal.fullScroll(View.FOCUS_DOWN));
    }
}
