package com.flagstudio.app;
import android.system.Os;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.json.JSONObject;

public final class FlagTransfer extends IFlagTransfer.Stub {
 private static final File DIR = new File("/data/local/tmp");
 private static final File TARGET = new File(DIR, "ClientAppSettings.json");
 public FlagTransfer() {}
 @Override public synchronized String stage(String json) {
  File tmp = null;
  try {
   if (json == null) throw new IOException("Missing JSON");
   byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
   if (bytes.length > 200000) throw new IOException("Configuration exceeds 200 KB");
   new JSONObject(json);
   tmp = File.createTempFile("flagstudio-", ".json", DIR);
   try (FileOutputStream out = new FileOutputStream(tmp)) { out.write(bytes); out.getFD().sync(); }
   Os.chmod(tmp.getAbsolutePath(), 0644);
   Os.rename(tmp.getAbsolutePath(), TARGET.getAbsolutePath());
   try (FileInputStream in = new FileInputStream(TARGET); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
    byte[] buf = new byte[8192]; int n;
    while ((n = in.read(buf)) != -1) { out.write(buf,0,n); if(out.size()>200000) throw new IOException("Readback too large"); }
    if (!Arrays.equals(bytes,out.toByteArray())) throw new IOException("Readback mismatch");
   }
   return "OK";
  } catch (Exception e) { return "Transfer failed: " + e; }
  finally { if (tmp != null) tmp.delete(); }
 }
 @Override public synchronized String clear() {
  try { if (TARGET.exists() && !TARGET.delete()) throw new IOException("Unable to delete staged file"); return "OK"; }
  catch(Exception e) { return "Cleanup failed: " + e; }
 }
 @Override public void destroy() { System.exit(0); }
}
