/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.nativecore;
import java.io.*;
import java.util.Properties;
import java.util.HashMap;
import java.util.Map;

/** Server-side settings. Defaults match OpenBlocks 1.7.10 dropblock. */
public final class ElevatorSettings {
    public final int range,maxBlocks;
    public final boolean ignoreAll,ignoreHalf,center,irregular;
    public final double xpRatio;
    private final Map<String,Integer> rules=new HashMap<String,Integer>();
    private ElevatorSettings(Properties p) {
        range=integer(p,"searchDistance",20,0,256);
        maxBlocks=integer(p,"maxPassThrough",4,0,Integer.MAX_VALUE);
        ignoreAll=Boolean.parseBoolean(p.getProperty("ignoreAllBlocks","false"));
        ignoreHalf=Boolean.parseBoolean(p.getProperty("ignoreHalfBlocks","false"));
        center=Boolean.parseBoolean(p.getProperty("centerOnBlock","false"));
        irregular=Boolean.parseBoolean(p.getProperty("irregularBlocksArePassable","true"));
        double ratio=Double.parseDouble(p.getProperty("elevatorXpDrainRatio","0"));
        if(!Double.isFinite(ratio)||ratio<0)throw new IllegalArgumentException("Invalid elevatorXpDrainRatio");
        xpRatio=ratio;
        for(String raw:p.getProperty("specialBlockRules","").split(",")) {
            String rule=raw.trim(); if(rule.isEmpty())continue;
            int last=rule.lastIndexOf(':'); if(last<1)throw new IllegalArgumentException("Invalid elevator rule: "+rule);
            String id=rule.substring(0,last),action=rule.substring(last+1);
            int value=action.equalsIgnoreCase("ignore")?0:action.equalsIgnoreCase("increment")?1:action.equalsIgnoreCase("abort")?2:-1;
            if(value<0||id.indexOf(':')<1)throw new IllegalArgumentException("Invalid elevator rule: "+rule);
            rules.put(id,value);
        }
    }
    private static int integer(Properties p,String key,int fallback,int min,int max){int n=Integer.parseInt(p.getProperty(key,Integer.toString(fallback)));if(n<min||n>max)throw new IllegalArgumentException("Invalid "+key);return n;}
    public int obstacle(String name,boolean normal){Integer rule=rules.get(name);return rule!=null?rule:(ignoreHalf&&!normal?0:1);}
    public static ElevatorSettings load(File dir){
        File file=new File(dir,"openblocks-native-elevator.properties");Properties p=new Properties();
        try { if(file.isFile()){try(InputStream in=new FileInputStream(file)){p.load(in);}}else{
            p.setProperty("searchDistance","20");p.setProperty("maxPassThrough","4");p.setProperty("ignoreAllBlocks","false");p.setProperty("ignoreHalfBlocks","false");p.setProperty("centerOnBlock","false");p.setProperty("irregularBlocksArePassable","true");p.setProperty("elevatorXpDrainRatio","0");p.setProperty("specialBlockRules","");
            dir.mkdirs();try(OutputStream out=new FileOutputStream(file)){p.store(out,"OpenBlocks Native elevator settings; restart to apply. Rules: mod:block:ignore,mod:block:abort");}
        }}catch(IOException ex){throw new IllegalStateException("Cannot load elevator configuration",ex);}
        return new ElevatorSettings(p);
    }
}
