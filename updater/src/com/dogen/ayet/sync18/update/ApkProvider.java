package com.dogen.ayet.sync18.update;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
public final class ApkProvider extends ContentProvider {
    private void check(Uri u){if(!"/release.apk".equals(u.getPath())||!UpdateCore.apk(getContext()).isFile())throw new IllegalArgumentException("Dosya yok");}
    @Override public boolean onCreate(){return true;}
    @Override public String getType(Uri u){check(u);return "application/vnd.android.package-archive";}
    @Override public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{check(u);if(!"r".equals(mode))throw new FileNotFoundException("Salt okunur");return ParcelFileDescriptor.open(UpdateCore.apk(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);}
    @Override public Cursor query(Uri u,String[] projection,String selection,String[] args,String sort){check(u);String[] cols=projection!=null?projection:new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};MatrixCursor c=new MatrixCursor(cols);Object[] values=new Object[cols.length];for(int j=0;j<cols.length;j++){if(OpenableColumns.DISPLAY_NAME.equals(cols[j]))values[j]="DOGEN_AYET.apk";if(OpenableColumns.SIZE.equals(cols[j]))values[j]=UpdateCore.apk(getContext()).length();}c.addRow(values);return c;}
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
