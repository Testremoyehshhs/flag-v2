package com.flagstudio.app;
import android.app.*; import android.os.*; import android.content.*; import android.graphics.Color; import android.graphics.Typeface; import android.view.*; import android.widget.*; import android.text.*; import org.json.*; import java.io.*; import java.nio.charset.StandardCharsets;
public class MainActivity extends Activity {
 private final Handler handler = new Handler(Looper.getMainLooper());
 private boolean transferBusy, bound, closed;
 private String pendingJson;
 private boolean pendingClear;
 private final int SHIZUKU_REQUEST = 42;
 private rikka.shizuku.Shizuku.UserServiceArgs serviceArgs;
 private final rikka.shizuku.Shizuku.OnRequestPermissionResultListener permissionListener = (request, result) -> {
  if(request != SHIZUKU_REQUEST) return;
  runOnUiThread(() -> { if(!transferBusy || closed) return; if(result == android.content.pm.PackageManager.PERMISSION_GRANTED) bindTransfer(); else finishTransfer("Shizuku permission denied", false); });
 };
 private final Runnable timeout = () -> finishTransfer("Shizuku timed out. Check that the service is running.", false);
 private final ServiceConnection connection = new ServiceConnection() {
  public void onServiceConnected(ComponentName name, IBinder binder) {
   if(!transferBusy || closed) return;
   IFlagTransfer service = IFlagTransfer.Stub.asInterface(binder);
   final String json = pendingJson; final boolean clear = pendingClear;
   new Thread(() -> {
    String result;
    try { result = clear ? service.clear() : service.stage(json); }
    catch(Exception e) { result = "Transfer failed: " + e; }
    final String response = result;
    runOnUiThread(() -> { if(!closed && transferBusy) finishTransfer(response, !clear && "OK".equals(response)); });
   }).start();
  }
  public void onServiceDisconnected(ComponentName name) { if(transferBusy) finishTransfer("Shizuku service disconnected", false); }
 };
 private void beginTransfer(boolean clear) {
  if(transferBusy) { toast("Transfer already in progress"); return; }
  try {
   if(!clear && getPackageManager().getLaunchIntentForPackage("com.roblox.client") == null) { toast("Roblox is not installed"); return; }
   pendingJson = clear ? null : parse().toString(2);
   if(!clear && pendingJson.getBytes(StandardCharsets.UTF_8).length > 200000) { toast("JSON exceeds 200 KB"); return; }
   if(!rikka.shizuku.Shizuku.pingBinder()) { toast("Start Shizuku first, then try again"); return; }
   pendingClear=clear; transferBusy=true;
   if(rikka.shizuku.Shizuku.checkSelfPermission()!=android.content.pm.PackageManager.PERMISSION_GRANTED) {
    rikka.shizuku.Shizuku.requestPermission(SHIZUKU_REQUEST);
    handler.postDelayed(timeout,60000);
   } else bindTransfer();
  } catch(Exception e) { finishTransfer("Cannot start transfer: " + e, false); }
 }
 private void bindTransfer() {
  try {
   handler.removeCallbacks(timeout);
   handler.postDelayed(timeout,30000);
   serviceArgs = new rikka.shizuku.Shizuku.UserServiceArgs(new ComponentName(getPackageName(),FlagTransfer.class.getName())).daemon(false).processNameSuffix("transfer").version(3);
   bound=true;
   rikka.shizuku.Shizuku.bindUserService(serviceArgs,connection);
  } catch(Exception e) { finishTransfer("Cannot bind Shizuku: " + e,false); }
 }
 private void finishTransfer(String result, boolean launch) {
  transferBusy=false; handler.removeCallbacks(timeout);
  if(bound) { bound=false; try { rikka.shizuku.Shizuku.unbindUserService(serviceArgs,connection,true); } catch(Exception ignored) {} }
  if(closed) return;
  if("OK".equals(result)) {
   if(launch) {
    toast("JSON transferred and verified. Roblox acceptance is unverified.");
    try { Intent i=getPackageManager().getLaunchIntentForPackage("com.roblox.client"); if(i!=null) startActivity(i); else toast("Roblox is not installed"); } catch(Exception e) { toast("Launch failed: " + e); }
   } else toast("Staged configuration cleared");
  } else new AlertDialog.Builder(this).setTitle("Flag transfer").setMessage(result).setPositiveButton("OK",null).show();
 }
 @Override protected void onDestroy() { closed=true; handler.removeCallbacks(timeout); rikka.shizuku.Shizuku.removeRequestPermissionResultListener(permissionListener); if(bound) { bound=false; try { rikka.shizuku.Shizuku.unbindUserService(serviceArgs,connection,true); } catch(Exception ignored) {} } super.onDestroy(); }

 EditText editor; TextView status; LinearLayout root; boolean dark; final int IMPORT=10, EXPORT=11; android.content.SharedPreferences prefs;
 int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
 TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(dark?0xffe8edf7:0xff162238);return t;}
 void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());root.addView(b,new LinearLayout.LayoutParams(-1,-2));}
 public void onCreate(Bundle b){super.onCreate(b);rikka.shizuku.Shizuku.addRequestPermissionResultListener(permissionListener);prefs=getSharedPreferences("flags",0);dark=prefs.getBoolean("dark",true);build(prefs.getString("json","{}"));}
 void build(String value){ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(36),dp(20),dp(24));root.setBackgroundColor(dark?0xff101827:0xfff1f5fa);scroll.addView(root);setContentView(scroll);
 TextView title=text("FLAG STUDIO",30);title.setTypeface(null,Typeface.BOLD);root.addView(title);root.addView(text("Roblox configuration workspace • Ad-free",15));
 button(dark?"Switch to light mode":"Switch to dark mode",()->{String old=editor.getText().toString();dark=!dark;prefs.edit().putBoolean("dark",dark).apply();build(old);});
 root.addView(text("ClientAppSettings.json",19));editor=new EditText(this);editor.setTextColor(dark?0xffe8edf7:0xff162238);editor.setTypeface(Typeface.MONOSPACE);editor.setTextSize(14);editor.setGravity(Gravity.TOP);editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);editor.setMinLines(9);editor.setText(value);root.addView(editor,new LinearLayout.LayoutParams(-1,-2));status=text("",14);root.addView(status);editor.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){prefs.edit().putString("json",s.toString()).apply();validate();}public void afterTextChanged(Editable e){}});validate();
 button("Format JSON",()->{try{editor.setText(parse().toString(2));}catch(Exception e){toast("Invalid JSON");}});
 button("Add flag",()->{EditText k=new EditText(this),v=new EditText(this);k.setHint("Flag name");v.setHint("Value");LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.addView(k);l.addView(v);new AlertDialog.Builder(this).setTitle("Add or update flag").setView(l).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{try{String key=k.getText().toString().trim();if(key.isEmpty())throw new Exception();JSONObject j=parse();j.put(key,v.getText().toString());editor.setText(j.toString(2));}catch(Exception e){toast("Enter a name and valid JSON");}}).show();});
 button("Save named preset",()->{try{parse();}catch(Exception e){toast("Invalid JSON");return;}EditText name=new EditText(this);new AlertDialog.Builder(this).setTitle("Preset name").setView(name).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{String n=name.getText().toString().trim();if(!n.isEmpty()){getSharedPreferences("presets",0).edit().putString(n,editor.getText().toString()).apply();toast("Preset saved");}}).show();});
 button("Load preset",()->{android.content.SharedPreferences p=getSharedPreferences("presets",0);String[] names=p.getAll().keySet().toArray(new String[0]);if(names.length==0){toast("No saved presets");return;}java.util.Arrays.sort(names);new AlertDialog.Builder(this).setTitle("Load preset (replaces editor)").setItems(names,(d,i)->editor.setText(p.getString(names[i],"{}"))).show();});
 button("Import JSON",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,IMPORT);});
 button("Export JSON",()->{try{parse();Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"ClientAppSettings.json");startActivityForResult(i,EXPORT);}catch(Exception e){toast("Invalid JSON");}});
 button("Copy JSON",()->{try{parse();((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Flags",editor.getText()));toast("Copied");}catch(Exception e){toast("Invalid JSON");}});
 button("Back up current configuration",()->{try{prefs.edit().putString("backup",parse().toString(2)).apply();toast("Backup saved");}catch(Exception e){toast("Invalid JSON");}});
 button("Restore configuration backup",()->{String backup=prefs.getString("backup",null);if(backup==null){toast("No backup saved");return;}new AlertDialog.Builder(this).setTitle("Restore backup?").setMessage("This replaces the editor contents only.").setNegativeButton("Cancel",null).setPositiveButton("Restore",(d,w)->editor.setText(backup)).show();});
 button("Check Shizuku service",()->{try{toast(!rikka.shizuku.Shizuku.pingBinder()?"Shizuku service is not running":rikka.shizuku.Shizuku.checkSelfPermission()==android.content.pm.PackageManager.PERMISSION_GRANTED?"Shizuku running • permission granted":"Shizuku running • permission required");}catch(Exception e){toast("Shizuku unavailable: "+e);}});
 button("Apply & Launch Roblox",()->new AlertDialog.Builder(this).setTitle("Transfer flags?").setMessage("Fully close Roblox before continuing. This replaces /data/local/tmp/ClientAppSettings.json with your JSON using Shizuku. The file may be readable by other processes; do not include secrets.").setNegativeButton("Cancel",null).setPositiveButton("Apply & Launch",(d,w)->beginTransfer(false)).show());
 button("Clear transferred configuration",()->new AlertDialog.Builder(this).setTitle("Clear staged file?").setMessage("This deletes /data/local/tmp/ClientAppSettings.json only. Close Roblox first.").setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->beginTransfer(true)).show());
 button("Launch Roblox without transfer",()->{Intent i=getPackageManager().getLaunchIntentForPackage("com.roblox.client");if(i!=null)startActivity(i);else toast("Roblox is not installed");});root.addView(text("Transfer uses Shizuku and a configuration path found in the supplied modified Roblox APK. Readback verifies transfer only; Roblox may reject unsupported flags. Clear the staged file when finished.",13));}

 JSONObject parse() throws JSONException {JSONTokener t=new JSONTokener(editor.getText().toString());Object o=t.nextValue();if(!(o instanceof JSONObject)||t.nextClean()!=0)throw new JSONException("Expected JSON object");return (JSONObject)o;}
 void validate(){try{status.setText("Valid JSON • "+parse().length()+" flags");}catch(Exception e){status.setText("Invalid JSON object");}}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null||d.getData()==null)return;try{if(r==IMPORT){try(InputStream in=getContentResolver().openInputStream(d.getData());ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>2000000)throw new IOException("File too large");}String s=new String(out.toByteArray(),StandardCharsets.UTF_8);JSONTokener t=new JSONTokener(s);Object o=t.nextValue();if(!(o instanceof JSONObject)||t.nextClean()!=0)throw new JSONException("Invalid object");editor.setText(((JSONObject)o).toString(2));}}else if(r==EXPORT){try(OutputStream out=getContentResolver().openOutputStream(d.getData())){out.write(parse().toString(2).getBytes(StandardCharsets.UTF_8));}toast("Exported");}}catch(Exception e){toast("File operation failed: "+e.getMessage());}}
}
