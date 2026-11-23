package com.drgenz;

import android.content.Context;
import java.io.*;
import java.lang.ref.SoftReference;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.GZIPInputStream;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Read-only medicine catalogue (AES-GCM encrypted, gzip-compressed shards, never copied into clinic.db).
 *
 * SECURITY NOTE: the encryption only obscures the data inside the APK (it stops casual unzipping). It is NOT protection against
 * a determined person: the app must be able to decrypt offline, so the key is necessarily recoverable from the app itself
 * (it is rebuilt from S0..S3 below). Do not describe this catalogue as secret or protected. Real access control would need the
 * data to stay on a server behind a login, which would end offline use. The source data is Apache-2.0 licensed
 * (see assets/THIRD_PARTY_LICENSES).
 *
 * Speed / memory fixes:
 *  - the last decrypted shard is kept (soft reference) as raw bytes, so typing letter after letter does not
 *    decrypt and unzip a 10 MB shard again for every keystroke;
 *  - a search scans the bytes and only builds objects for the lines that match (was: split the whole 10 MB text
 *    into 30,000 strings and parse every line as CSV on every search);
 *  - OutOfMemoryError is caught, so a low-memory device shows "no results" instead of closing the app.
 * Call search() from a background thread (MainActivity.catalogSearchAsync does this).
 */
public final class MedicineCatalog {
    public static final int COUNT = 248218;
    private static final String ASSET_ROOT = "medicine_catalog/";
    private static final int[] S0 = {100,27,20,18,-112,35,51,-52,-117,-46,-102,-100,-100,-54,108,-94,-111,-98,-28,-83,60,79,40,-63,-55,-34,8,14,-32,-40,-109,75};
    private static final int[] S1 = {-12,82,-13,-34,32,-20,93,-101,-41,90,71,40,-76,-27,-1,-25,81,-111,54,105,111,81,101,28,74,79,-68,27,-20,-76,33,-62};
    private static final int[] S2 = {-71,69,-92,-18,76,-62,82,3,98,61,106,-23,47,99,91,23,28,84,-93,103,-21,119,-74,17,35,108,39,88,18,-117,-35,-31};
    private static final int[] S3 = {108,20,-29,65,-110,-43,16,-1,16,-7,28,-55,-11,63,4,-47,-35,45,62,-77,-51,-54,-91,-56,1,39,48,-118,-42,13,116,-89};
    private static volatile String[] header;
    private static final Object LOCK = new Object();
    private static final class Shard { final String id; final byte[] data; final int len; Shard(String i,byte[] d,int l){id=i;data=d;len=l;} }
    private static SoftReference<Shard> cache;
    private static final String[] WANTED = {"id","name","Chemical Class","Habit Forming","Therapeutic Class","Action Class","use0","use1","use2","use3","use4","substitute0","substitute1","substitute2","substitute3","substitute4","sideEffect0","sideEffect1","sideEffect2","sideEffect3","sideEffect4","sideEffect5","sideEffect6","sideEffect7","sideEffect8","sideEffect9","sideEffect10","sideEffect11","sideEffect12","sideEffect13","sideEffect14","sideEffect15","sideEffect16","sideEffect17","sideEffect18","sideEffect19","sideEffect20","sideEffect21","sideEffect22","sideEffect23","sideEffect24","sideEffect25","sideEffect26","sideEffect27","sideEffect28","sideEffect29","sideEffect30","sideEffect31","sideEffect32","sideEffect33","sideEffect34","sideEffect35","sideEffect36","sideEffect37","sideEffect38","sideEffect39","sideEffect40","sideEffect41"};
    private MedicineCatalog(){}

    private static byte[] key(){
        byte[] k=new byte[32];
        for(int i=0;i<32;i++) k[i]=(byte)(S0[i]^S1[i]^S2[i]^S3[i]);
        return k;
    }

    private static String shardFor(String q){
        if(q==null || q.trim().isEmpty()) return "a";
        char c=Character.toLowerCase(q.trim().charAt(0));
        return (c>='a' && c<='z') ? String.valueOf(c) : "a";
    }

    private static Shard loadShard(Context ctx,String shard) throws Exception{
        synchronized(LOCK){
            Shard s=cache==null?null:cache.get();
            if(s!=null && s.id.equals(shard)) return s;
            cache=null;
            byte[] enc;
            try(InputStream in=ctx.getAssets().open(ASSET_ROOT+shard+".dgm")){
                ByteArrayOutputStream out=new ByteArrayOutputStream(Math.max(1024,in.available()+16));
                byte[] b=new byte[16384]; int n;
                while((n=in.read(b))>0) out.write(b,0,n);
                enc=out.toByteArray();
            }
            if(enc.length<13) throw new IOException("Invalid catalogue shard");
            Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key(),"AES"),new GCMParameterSpec(128,Arrays.copyOfRange(enc,0,12)));
            byte[] gz=c.doFinal(enc,12,enc.length-12);
            enc=null;
            byte[] buf=new byte[8*1024*1024]; int len=0;
            try(GZIPInputStream gin=new GZIPInputStream(new ByteArrayInputStream(gz),65536)){
                while(true){
                    if(len==buf.length) buf=Arrays.copyOf(buf,buf.length+(buf.length>>1));
                    int n=gin.read(buf,len,buf.length-len);
                    if(n<0) break;
                    len+=n;
                }
            }
            s=new Shard(shard,buf,len);
            cache=new SoftReference<>(s);
            return s;
        }
    }

    private static String[] splitCsv(String line){
        ArrayList<String> out=new ArrayList<>(); StringBuilder cur=new StringBuilder(); boolean q=false;
        for(int i=0;i<line.length();i++){
            char c=line.charAt(i);
            if(q){
                if(c=='"'){
                    if(i+1<line.length() && line.charAt(i+1)=='"'){cur.append('"');i++;}
                    else q=false;
                } else cur.append(c);
            } else if(c=='"') q=true;
            else if(c==','){out.add(cur.toString());cur.setLength(0);}
            else cur.append(c);
        }
        out.add(cur.toString());
        return out.toArray(new String[0]);
    }

    private static String nz(String s){return s==null?"":s.trim();}
    private static int indexOf(String[] a,String name){for(int i=0;i<a.length;i++)if(a[i].equals(name))return i;return -1;}
    private static int nl(byte[] d,int from,int len){for(int i=from;i<len;i++)if(d[i]=='\n')return i;return -1;}

    // Text of CSV field number idx in the line d[start,end), read straight from the bytes.
    private static String fieldAt(byte[] d,int start,int end,int idx){
        int i=start,field=0;
        while(i<=end){
            int fs=i,fe; boolean quoted=i<end && d[i]=='"';
            if(quoted){
                i++;
                while(i<end){ if(d[i]=='"'){ if(i+1<end && d[i+1]=='"'){i+=2;continue;} break; } i++; }
                fe=Math.min(i+1,end);
                int j=fe; while(j<end && d[j]!=',') j++;
                i=j;
            }else{
                while(i<end && d[i]!=',') i++;
                fe=i;
            }
            if(field==idx){
                String v=new String(d,fs,fe-fs,StandardCharsets.UTF_8);
                if(quoted && v.length()>=2) v=v.substring(1,v.endsWith("\"")?v.length()-1:v.length()).replace("\"\"","\"");
                return v.trim();
            }
            field++; i++;
        }
        return "";
    }

    private static void scan(Shard s,String q,int limit,List<Map<String,String>> out){
        byte[] d=s.data; int len=s.len;
        int e=nl(d,0,len); if(e<0) return;
        int he=(e>0 && d[e-1]=='\r')?e-1:e;
        String[] hdr=splitCsv(new String(d,0,he,StandardCharsets.UTF_8));
        if(header==null) header=hdr;
        int ni=indexOf(hdr,"name"); if(ni<0) return;
        int[] wi=new int[WANTED.length];
        for(int i=0;i<WANTED.length;i++) wi[i]=indexOf(hdr,WANTED[i]);
        int pos=e+1;
        while(pos<len && out.size()<limit){
            e=nl(d,pos,len); if(e<0) e=len;
            int end=(e>pos && d[e-1]=='\r')?e-1:e;
            if(end>pos){
                String name=fieldAt(d,pos,end,ni);
                if(q.isEmpty() || name.toLowerCase(Locale.ROOT).contains(q)){
                    String[] f=splitCsv(new String(d,pos,end-pos,StandardCharsets.UTF_8));
                    HashMap<String,String> m=new HashMap<>();
                    for(int i=0;i<WANTED.length;i++){int ci=wi[i]; if(ci>=0 && ci<f.length) m.put(WANTED[i],nz(f[ci]));}
                    out.add(m);
                }
            }
            pos=e+1;
        }
    }

    public static List<Map<String,String>> search(Context ctx,String query,int limit){
        String q=nz(query).toLowerCase(Locale.ROOT);
        ArrayList<Map<String,String>> out=new ArrayList<>();
        // shards are a..z by first letter; names starting with a digit or symbol have no shard (same as before)
        if(!q.isEmpty() && (q.charAt(0)<'a' || q.charAt(0)>'z')) return out;
        try{
            scan(loadShard(ctx,shardFor(q)),q,limit,out);
        }catch(Throwable t){   // includes OutOfMemoryError: never take the app down
            android.util.Log.w("DrGenZ", "MedicineCatalog search failed", t);
            synchronized(LOCK){cache=null;}
        }
        return out;
    }

    // ---- Added for the illness search ("medicines for fever"): scans ALL shards, not just one letter ----
    public interface RowVisitor { void visit(String name,String actionClass,String[] uses); }
    /** Like RowVisitor, and also gets the row's side effects (up to 42, empty strings where there is none). */
    public interface RowVisitorFull { void visit(String name,String actionClass,String[] uses,String[] sideEffects); }

    /**
     * Streams every medicine whose raw row text contains one of the needles (lower-case ASCII, matched ignoring case).
     * Only those rows are parsed, so a whole-catalogue pass stays fast. Returns false when cancelled or when a shard
     * could not be read (never throws).
     */
    public static boolean scanRows(Context ctx,List<String> needles,final RowVisitor visitor,java.util.concurrent.atomic.AtomicBoolean cancel){
        return scanRowsFull(ctx,needles,(n,a,u,s)->visitor.visit(n,a,u),cancel);
    }

    /** Same pass as scanRows, but the visitor also receives each matching row's side effects. */
    public static boolean scanRowsFull(Context ctx,List<String> needles,RowVisitorFull visitor,java.util.concurrent.atomic.AtomicBoolean cancel){
        byte[][] nd=new byte[needles.size()][];
        boolean[] first=new boolean[256];
        for(int i=0;i<nd.length;i++){nd[i]=needles.get(i).toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8); if(nd[i].length>0)first[nd[i][0]&0xFF]=true;}
        try{
            for(char c='a';c<='z';c++){
                if(cancel!=null&&cancel.get())return false;
                Shard s=loadShard(ctx,String.valueOf(c));
                byte[] d=s.data; int len=s.len;
                int e=nl(d,0,len); if(e<0)continue;
                int he=(e>0 && d[e-1]=='\r')?e-1:e;
                String[] hdr=splitCsv(new String(d,0,he,StandardCharsets.UTF_8));
                int ni=indexOf(hdr,"name"), ai=indexOf(hdr,"Action Class");
                int[] ui=new int[5]; for(int i=0;i<5;i++)ui[i]=indexOf(hdr,"use"+i);
                int[] si=new int[42]; for(int i=0;i<42;i++)si[i]=indexOf(hdr,"sideEffect"+i);
                int pos=e+1, rows=0;
                while(pos<len){
                    e=nl(d,pos,len); if(e<0)e=len;
                    int end=(e>pos && d[e-1]=='\r')?e-1:e;
                    if(end>pos && containsAny(d,pos,end,nd,first)){
                        String[] f=splitCsv(new String(d,pos,end-pos,StandardCharsets.UTF_8));
                        String[] uses=new String[5];
                        for(int i=0;i<5;i++)uses[i]=(ui[i]>=0&&ui[i]<f.length)?nz(f[ui[i]]):"";
                        String[] sides=new String[42];
                        for(int i=0;i<42;i++)sides[i]=(si[i]>=0&&si[i]<f.length)?nz(f[si[i]]):"";
                        visitor.visit((ni>=0&&ni<f.length)?nz(f[ni]):"",(ai>=0&&ai<f.length)?nz(f[ai]):"",uses,sides);
                    }
                    pos=e+1;
                    if((++rows&2047)==0 && cancel!=null && cancel.get())return false;
                }
            }
            return true;
        }catch(Throwable t){   // includes OutOfMemoryError: never take the app down
            android.util.Log.w("DrGenZ", "MedicineCatalog scanRows failed", t);
            synchronized(LOCK){cache=null;}
            return false;
        }
    }

    private static boolean containsAny(byte[] d,int from,int to,byte[][] nd,boolean[] first){
        for(int i=from;i<to;i++){
            int b=d[i]&0xFF; if(b>='A'&&b<='Z')b+=32;
            if(!first[b])continue;
            for(byte[] n:nd){
                int m=n.length; if(m==0||i+m>to||(n[0]&0xFF)!=b)continue;
                int j=1;
                for(;j<m;j++){int x=d[i+j]&0xFF; if(x>='A'&&x<='Z')x+=32; if(x!=(n[j]&0xFF))break;}
                if(j==m)return true;
            }
        }
        return false;
    }

    public static Map<String,String> findByName(Context ctx,String name){
        if(name==null||name.trim().isEmpty())return null;
        List<Map<String,String>> r=search(ctx,name.trim(),100);
        for(Map<String,String> m:r)if(nz(m.get("name")).equalsIgnoreCase(name.trim()))return m;
        return r.isEmpty()?null:r.get(0);
    }

    public static String summary(Map<String,String> m){
        if(m==null)return "";
        StringBuilder s=new StringBuilder();
        s.append("Medicine: ").append(nz(m.get("name")));
        s.append("\nPRIORITY CLINICAL INFORMATION");
        s.append("\nDosage and administration: Not supplied in this Indian medicine catalogue record. Check the approved product information.");
        s.append("\nContraindications: Not supplied in this Indian medicine catalogue record. Do not assume there are none.");
        StringBuilder prioritySide=new StringBuilder();
        for(int i=0;i<42;i++){String v=nz(m.get("sideEffect"+i));if(!v.isEmpty()){if(prioritySide.length()>0)prioritySide.append(", ");prioritySide.append(v);}}
        s.append("\nSide effects: ").append(prioritySide.length()>0?prioritySide.toString():"Not listed in this record; this does not mean there are no side effects.");
        if(!nz(m.get("Therapeutic Class")).isEmpty())s.append("\nTherapeutic Class: ").append(m.get("Therapeutic Class"));
        if(!nz(m.get("Action Class")).isEmpty())s.append("\nAction Class: ").append(m.get("Action Class"));
        if(!nz(m.get("Chemical Class")).isEmpty())s.append("\nChemical Class: ").append(m.get("Chemical Class"));
        if(!nz(m.get("Habit Forming")).isEmpty())s.append("\nHabit Forming: ").append(m.get("Habit Forming"));
        StringBuilder uses=new StringBuilder(), subs=new StringBuilder(), side=new StringBuilder();
        for(int i=0;i<5;i++){String v=nz(m.get("use"+i));if(!v.isEmpty()){if(uses.length()>0)uses.append(", ");uses.append(v);}}
        for(int i=0;i<5;i++){String v=nz(m.get("substitute"+i));if(!v.isEmpty()){if(subs.length()>0)subs.append(", ");subs.append(v);}}
        if(uses.length()>0)s.append("\nUses: ").append(uses);
        if(subs.length()>0)s.append("\nSubstitutes: ").append(subs);
        return s.toString();
    }
}
