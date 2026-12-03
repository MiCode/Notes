package net.micode.notes.tests;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Instrumentation;
import android.app.UiAutomation;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.text.format.DateUtils;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Pattern;
import net.micode.notes.R;
import net.micode.notes.data.Notes;
import net.micode.notes.model.WorkingNote;
import net.micode.notes.tool.ReminderScheduler;
import net.micode.notes.tool.ResourceParser;
import net.micode.notes.ui.NoteEditActivity;
import org.json.JSONArray;
import org.json.JSONObject;

/** Focused UI recheck: production inputs, visible preview/header, DB and system alarm. */
@SuppressLint("NewApi") // Dedicated API-36 acceptance APK, outside production sources.
public class ReminderHeaderRecheck extends Instrumentation {
    private Bundle args;
    private Context context;
    private File output;
    private int passed;
    private long noteId;
    private NoteEditActivity activity;
    private final StringBuilder log=new StringBuilder();
    private final JSONArray cases=new JSONArray();
    private final JSONObject result=new JSONObject();

    @Override public void onCreate(Bundle arguments) {super.onCreate(arguments);args=arguments;start();}
    private void check(String name,boolean ok) {
        if(!ok)throw new AssertionError(name);
        passed++;log.append("PASS ").append(name).append('\n');
        Bundle progress=new Bundle();progress.putString("stream","PASS "+name+"\n");sendStatus(0,progress);
    }
    private void main(Runnable task){runOnMainSync(task);waitForIdleSync();}
    private void write(String name,String value) throws Exception {
        try(FileOutputStream stream=new FileOutputStream(new File(output,name))) {
            stream.write(value.getBytes(StandardCharsets.UTF_8));
        }
    }
    private AccessibilityNodeInfo text(AccessibilityNodeInfo root,String prefix) {
        if(root==null)return null;
        if(root.getText()!=null && root.getText().toString().startsWith(prefix))return root;
        for(int i=0;i<root.getChildCount();i++) {
            AccessibilityNodeInfo node=text(root.getChild(i),prefix);if(node!=null)return node;
        }
        return null;
    }
    private AccessibilityNodeInfo byId(String id) {
        for(int attempt=0;attempt<50;attempt++) {
            AccessibilityNodeInfo root=getUiAutomation().getRootInActiveWindow();
            if(root!=null) {
                java.util.List<AccessibilityNodeInfo> found=root.findAccessibilityNodeInfosByViewId(id);
                if(!found.isEmpty())return found.get(0);
            }
            SystemClock.sleep(100);
        }
        throw new AssertionError("Missing UI id "+id);
    }
    private AccessibilityNodeInfo waitText(String prefix) {
        for(int attempt=0;attempt<50;attempt++) {
            AccessibilityNodeInfo found=text(getUiAutomation().getRootInActiveWindow(),prefix);
            if(found!=null)return found;SystemClock.sleep(100);
        }
        throw new AssertionError("Missing UI text "+prefix);
    }
    private void tap(AccessibilityNodeInfo node) {
        Rect rect=new Rect();node.getBoundsInScreen(rect);
        if(rect.isEmpty())throw new AssertionError("Empty observed UI bounds");
        long now=SystemClock.uptimeMillis();
        MotionEvent down=MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,rect.centerX(),rect.centerY(),0);
        MotionEvent up=MotionEvent.obtain(now,now+60,MotionEvent.ACTION_UP,rect.centerX(),rect.centerY(),0);
        getUiAutomation().injectInputEvent(down,true);getUiAutomation().injectInputEvent(up,true);
        down.recycle();up.recycle();waitForIdleSync();SystemClock.sleep(200);
    }
    private void click(String prefix){tap(waitText(prefix));}
    private void menu(int stringId) {
        sendKeyDownUpSync(KeyEvent.KEYCODE_MENU);waitForIdleSync();click(activity.getString(stringId));
    }
    private void shot(String name) throws Exception {
        waitForIdleSync();SystemClock.sleep(900);
        Bitmap bitmap=getUiAutomation().takeScreenshot();
        if(bitmap==null)throw new AssertionError("No screenshot");
        try(FileOutputStream stream=new FileOutputStream(new File(output,name+".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG,100,stream);
        }
        bitmap.recycle();
    }
    private String iso(long millis) {
        SimpleDateFormat format=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z",Locale.ROOT);
        format.setTimeZone(TimeZone.getDefault());return format.format(millis);
    }
    private long saved(){return WorkingNote.load(context,noteId).getAlertDate();}
    private String header() {
        final String[] value={""};
        main(()->value[0]=((TextView)activity.findViewById(R.id.tv_alert_date)).getText().toString());
        return value[0];
    }
    private void open() {
        activity=(NoteEditActivity)startActivitySync(new Intent(context,NoteEditActivity.class)
                .setAction(Intent.ACTION_VIEW).putExtra(Intent.EXTRA_UID,noteId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK));
        main(()->((InputMethodManager)context.getSystemService(Context.INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(activity.getWindow().getDecorView().getWindowToken(),0));
    }
    private String alarms(String name) throws Exception {
        ParcelFileDescriptor descriptor=getUiAutomation().executeShellCommand("dumpsys alarm");
        StringBuilder data=new StringBuilder();
        try(FileInputStream stream=new ParcelFileDescriptor.AutoCloseInputStream(descriptor)) {
            byte[] buffer=new byte[8192];int n;
            while((n=stream.read(buffer))!=-1)data.append(new String(buffer,0,n,StandardCharsets.UTF_8));
        }
        write(name+"-alarm.txt",data.toString());return data.toString();
    }
    private boolean scheduled(String data,long due) {
        return Pattern.compile("RTC_WAKEUP #\\d+: Alarm\\{[^\\n]*origWhen "+due+"[^\\n]*net\\.micode\\.notes").matcher(data).find();
    }
    private void rotate(int rotation){getUiAutomation().setRotation(rotation);SystemClock.sleep(1200);waitForIdleSync();}
    private void verifySaved(String name,String preview,long expected,boolean exactText) throws Exception {
        long date=saved();String title=header();
        JSONObject row=new JSONObject().put("case",name).put("note_id",noteId)
                .put("preview",preview).put("saved_header",title).put("expected_epoch_ms",expected)
                .put("saved_epoch_ms",date).put("saved_local",iso(date));cases.put(row);
        check(name+"-database-equals-selected-time",date==expected);
        if(exactText)check(name+"-preview-equals-saved-header",preview.equals(title));
        else check(name+"-header-equals-selected-date-time",title.equals(DateUtils.formatDateTime(activity,expected,
                DateUtils.FORMAT_SHOW_DATE|DateUtils.FORMAT_SHOW_TIME)));
        check(name+"-header-is-not-relative-one-hour",!title.contains("1小时后") && !title.contains("1 小时后"));
        check(name+"-system-alarm-equals-database",scheduled(alarms(name+"-saved"),date));
        shot(name+"-saved");
        rotate(UiAutomation.ROTATION_FREEZE_90);
        check(name+"-landscape-header-and-time-unchanged",title.equals(header()) && saved()==date);
        shot(name+"-landscape");
        rotate(UiAutomation.ROTATION_FREEZE_0);
        check(name+"-portrait-header-and-time-unchanged",title.equals(header()) && saved()==date);
        main(activity::finish);open();
        check(name+"-reopen-header-and-time-unchanged",title.equals(header()) && saved()==date);
        check(name+"-rotation-reopen-keep-system-alarm",scheduled(alarms(name+"-reopened"),date));
        row.put("rotation_and_reopen_epoch_ms",saved()).put("rotation_and_reopen_header",header());
    }
    private void cancel(String name,long due) throws Exception {
        menu(R.string.menu_remove_remind);
        check(name+"-cancel-database-zero",saved()==0);
        main(()->check(name+"-cancel-header-icon-hidden",
                activity.findViewById(R.id.tv_alert_date).getVisibility()==View.GONE &&
                activity.findViewById(R.id.iv_alert_icon).getVisibility()==View.GONE));
        check(name+"-cancel-system-alarm-removed",!scheduled(alarms(name+"-cancelled"),due));
        shot(name+"-cancelled");
    }
    private void safeMinute() {
        int second=Calendar.getInstance().get(Calendar.SECOND);
        if(second>50)SystemClock.sleep((62-second)*1000L);
    }
    private void quick(String name,int stringId,boolean tomorrow) throws Exception {
        safeMinute();menu(R.string.menu_alert);
        String label=activity.getString(stringId);
        String row=waitText(label).getText().toString();
        String preview=row.substring(row.indexOf('\n')+1);
        shot(name+"-preview");
        long chosen=System.currentTimeMillis();
        Calendar expected=Calendar.getInstance();expected.setTimeInMillis(chosen);
        expected.set(Calendar.SECOND,0);expected.set(Calendar.MILLISECOND,0);
        if(tomorrow){expected.add(Calendar.DAY_OF_YEAR,1);expected.set(Calendar.HOUR_OF_DAY,9);expected.set(Calendar.MINUTE,0);}
        else expected.add(Calendar.HOUR_OF_DAY,2);
        click(label);verifySaved(name,preview,expected.getTimeInMillis(),true);
        cancel(name,expected.getTimeInMillis());
    }
    private AccessibilityNodeInfo input(AccessibilityNodeInfo root) {
        if(root!=null && "android.widget.EditText".contentEquals(root.getClassName()))return root;
        if(root!=null)for(int i=0;i<root.getChildCount();i++){AccessibilityNodeInfo found=input(root.getChild(i));if(found!=null)return found;}
        return null;
    }
    private void setNumber(String id,String value) {
        AccessibilityNodeInfo edit=input(byId("net.micode.notes:id/"+id));
        if(edit==null)throw new AssertionError("No spinner input "+id);
        edit.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
        Bundle text=new Bundle();text.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,value);
        if(!edit.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,text))throw new AssertionError("Cannot enter "+id);
        edit.performAction(AccessibilityNodeInfo.ACTION_CLEAR_FOCUS);waitForIdleSync();SystemClock.sleep(300);
    }
    private void custom() throws Exception {
        menu(R.string.menu_alert);click(activity.getString(R.string.reminder_custom_time));
        String initial=byId("android:id/alertTitle").getText().toString();
        java.util.regex.Matcher fields=Pattern.compile("(\\d{4})年(\\d+)月(\\d+)日.*?(\\d+):(\\d+)").matcher(initial);
        if(!fields.find())throw new AssertionError("Cannot read actual custom preview: "+initial);
        Calendar expected=Calendar.getInstance();expected.clear();
        expected.set(Integer.parseInt(fields.group(1)),Integer.parseInt(fields.group(2))-1,Integer.parseInt(fields.group(3)),18,25);
        expected.add(Calendar.DAY_OF_YEAR,1);
        check("custom-date-scroll-action",byId("net.micode.notes:id/date").performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD));
        SystemClock.sleep(400);setNumber("hour","18");setNumber("minute","25");
        String preview=byId("android:id/alertTitle").getText().toString();
        check("custom-preview-selected-future-date",preview.equals(DateUtils.formatDateTime(activity,expected.getTimeInMillis(),
                DateUtils.FORMAT_SHOW_YEAR|DateUtils.FORMAT_SHOW_DATE|DateUtils.FORMAT_SHOW_TIME|DateUtils.FORMAT_24HOUR)));
        shot("03-custom-preview");click(activity.getString(R.string.datetime_dialog_ok));
        verifySaved("03-custom",preview,expected.getTimeInMillis(),false);
        cancel("03-custom",expected.getTimeInMillis());
        rotate(UiAutomation.ROTATION_FREEZE_90);
        main(()->check("cancelled-landscape-stays-hidden",activity.findViewById(R.id.tv_alert_date).getVisibility()==View.GONE && saved()==0));
        shot("04-cancelled-landscape");rotate(UiAutomation.ROTATION_FREEZE_0);
        main(activity::finish);open();
        main(()->check("cancelled-reopen-stays-hidden",activity.findViewById(R.id.tv_alert_date).getVisibility()==View.GONE && saved()==0));
    }
    private void expired() throws Exception {
        main(activity::finish);
        WorkingNote note=WorkingNote.load(context,noteId);long past=System.currentTimeMillis()-120000;
        note.setAlertDate(past,true);note.saveNote();open();
        check("expired-title-retained",header().equals(activity.getString(R.string.note_alert_expired)) && saved()==past);
        shot("05-expired");
        JSONObject row=new JSONObject().put("case","expired-fixture").put("saved_header",header())
                .put("saved_epoch_ms",past).put("saved_local",iso(past));cases.put(row);
        cancel("05-expired",past);main(activity::finish);
    }
    @Override public void onStart() {
        context=getTargetContext();Bundle summary=new Bundle();boolean ok=false;
        try {
            String run=args.getString("run_id");
            if(run==null || !run.matches("[A-Za-z0-9_-]+"))throw new AssertionError("Unique run_id required");
            output=context.getExternalFilesDir("header-recheck/"+run);output.mkdirs();
            result.put("tested_production_sha",args.getString("tested_sha")).put("run_id",run)
                    .put("device_start",iso(System.currentTimeMillis())).put("timezone",TimeZone.getDefault().getID());
            android.accessibilityservice.AccessibilityServiceInfo info=getUiAutomation().getServiceInfo();
            info.flags|=android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
            getUiAutomation().setServiceInfo(info);rotate(UiAutomation.ROTATION_FREEZE_0);
            WorkingNote note=WorkingNote.createEmptyNote(context,Notes.ID_ROOT_FOLDER,AppWidgetManager.INVALID_APPWIDGET_ID,
                    Notes.TYPE_WIDGET_INVALIDE,ResourceParser.YELLOW);
            note.setWorkingText("胡嘉豪 提醒标题复测 "+run);check("fixture-created",note.saveNote());noteId=note.getNoteId();open();
            quick("01-two-hours",R.string.reminder_in_two_hours,false);
            quick("02-tomorrow-nine",R.string.reminder_tomorrow_morning,true);
            custom();expired();ok=true;
        }catch(Throwable error){log.append("FAIL ").append(android.util.Log.getStackTraceString(error));
            try{if(output!=null)shot("failure");}catch(Exception ignored){}
        }
        try {
            result.put("passed",passed).put("failures",ok?0:1).put("cases",cases)
                    .put("device_finish",iso(System.currentTimeMillis()));
            if(output!=null){write("result.json",result.toString(2));write("test.log",log.toString());}
        }catch(Exception error){ok=false;log.append(error);}
        summary.putInt("passed",passed);summary.putInt("failures",ok?0:1);
        summary.putString("stream",log+"RESULT: "+passed+" passed, "+(ok?0:1)+" failed\n");
        finish(ok?Activity.RESULT_OK:Activity.RESULT_CANCELED,summary);
    }
}
