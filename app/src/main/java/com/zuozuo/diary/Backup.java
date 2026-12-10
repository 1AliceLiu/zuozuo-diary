package com.zuozuo.diary;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.*;

public final class Backup {
    // shortcut: 250 MB uncompressed per backup; use streamed database backups for larger libraries.
    static final long LIMIT=250L*1024*1024;
    static Set<String> photos(Models.Data d) { Set<String> names=new HashSet<>(); for(Models.Entry e:d.entries) names.addAll(e.photos); return names; }
    public static void write(Context c, OutputStream output) throws Exception {
        synchronized(Store.LOCK) {
            Models.Data data=Store.load(c); Set<String> names=photos(data); byte[] json=Store.bytes(data);
            long size=json.length; for(String name:names) { File f=new File(Store.media(c),name); if(!f.isFile()) throw new IOException("找不到照片，备份未完成："+name); Models.require(f.length()<=Store.MAX_BYTES,"单张照片超过备份限制"); size+=f.length(); }
            Models.require(size<=LIMIT,"备份总量超过 250 MB，当前版本暂不支持导出这么大的备份");
            try(ZipOutputStream zip=new ZipOutputStream(output)) {
                zip.putNextEntry(new ZipEntry("diary.json")); zip.write(json); zip.closeEntry();
                for(String name:names) { zip.putNextEntry(new ZipEntry("photos/"+name)); Files.copy(new File(Store.media(c),name).toPath(),zip); zip.closeEntry(); }
            }
        }
    }
    public static class Prepared implements AutoCloseable {
        public Models.Data data; final File staging;
        Prepared(Models.Data d,File dir) { data=d; staging=dir; }
        public void close() { File[] files=staging.listFiles(); if(files!=null)for(File f:files)f.delete(); staging.delete(); }
    }
    public static Prepared prepare(Context c, InputStream input) throws Exception {
        File staging=new File(c.getCacheDir(),"restore-"+Models.id()); if(!staging.mkdirs()) throw new IOException("无法准备恢复目录");
        Prepared prepared=new Prepared(null,staging); Set<String> seen=new HashSet<>(); long total=0;
        try(ZipInputStream zip=new ZipInputStream(input)) {
            ZipEntry entry; byte[] buf=new byte[16384];
            while((entry=zip.getNextEntry())!=null) {
                String name=entry.getName();
                Models.require(!entry.isDirectory() && (name.equals("diary.json") || name.matches("photos/[A-Za-z0-9-]{1,80}\\.jpg")),"备份含有不支持的路径");
                Models.require(seen.add(name) && seen.size()<=100001,"备份含有重复或过多文件");
                File outFile=new File(staging,name.equals("diary.json")?name:name.substring(7)); long fileSize=0;
                try(FileOutputStream out=new FileOutputStream(outFile)) {
                    int n; while((n=zip.read(buf))!=-1) { total+=n; fileSize+=n; Models.require(total<=LIMIT && fileSize<=16*1024*1024,"备份文件过大"); out.write(buf,0,n); }
                }
                zip.closeEntry();
            }
            Models.require(seen.contains("diary.json"),"备份缺少数据文件");
            prepared.data=Store.decode(new String(Files.readAllBytes(new File(staging,"diary.json").toPath()),StandardCharsets.UTF_8));
            for(String name:photos(prepared.data)) {File image=new File(staging,name);Models.require(image.isFile(),"备份缺少记录中的照片");android.graphics.BitmapFactory.Options bounds=new android.graphics.BitmapFactory.Options();bounds.inJustDecodeBounds=true;android.graphics.BitmapFactory.decodeFile(image.getPath(),bounds);Models.require(bounds.outWidth>0&&bounds.outHeight>0,"备份中的照片已损坏");}
            return prepared;
        } catch(Exception e) { prepared.close(); throw e; }
    }
    public static void restore(Context c, Prepared prepared) throws Exception {
        synchronized(Store.LOCK) {
            // Give imported photos fresh names so an interrupted restore cannot overwrite existing photos.
            Models.Data data=Store.decode(Store.encode(prepared.data)); Map<String,String> renamed=new HashMap<>(); List<File> added=new ArrayList<>();
            try {
                for(String old:photos(data)) { String name=Models.id()+".jpg"; File file=new File(Store.media(c),name); added.add(file); Files.copy(new File(prepared.staging,old).toPath(),file.toPath()); renamed.put(old,name); }
                for(Models.Entry e:data.entries) for(int i=0;i<e.photos.size();i++) e.photos.set(i,renamed.get(e.photos.get(i)));
                for(Models.Reminder r:data.reminders) r.lastNotified="";
                Store.save(c,data);
            } catch(Exception e) { for(File f:added) f.delete(); throw e; }
        }
    }
}
