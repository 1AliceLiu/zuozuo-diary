package com.zuozuo.diary;

import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import java.io.*;
import java.util.*;

public final class PdfExport {
    public static void write(List<String> lines,OutputStream output) throws IOException {
        write(lines,output,Collections.emptyList());
    }
    public static void write(List<String> lines,OutputStream output,List<Reports.WeightSeries> charts) throws IOException {
        if(output==null)throw new IOException("无法打开 PDF 文件");
        PdfDocument pdf=new PdfDocument();Paint text=new Paint(Paint.ANTI_ALIAS_FLAG);text.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));text.setTextSize(11);text.setColor(Color.rgb(32,55,43));PdfDocument.Page page=null;Canvas canvas=null;float y=48;int number=0;
        try {
            for(int row=0;row<lines.size();row++){
                String raw=lines.get(row);boolean title=row==0;boolean heading=raw.startsWith("【");text.setTextSize(title?20:heading?13:11);text.setTypeface(Typeface.create("sans-serif",title||heading?Typeface.BOLD:Typeface.NORMAL));
                for(String paragraph:raw.split("\n",-1)) {
                    String rest=paragraph.isEmpty()?" ":paragraph;
                    while(!rest.isEmpty()) {
                        if(page==null||y>780){if(page!=null){footer(canvas,number);pdf.finishPage(page);}page=pdf.startPage(new PdfDocument.PageInfo.Builder(595,842,++number).create());canvas=page.getCanvas();y=48;}
                        int count=text.breakText(rest,true,499,null);if(count<1)count=1;String line=rest.substring(0,count);canvas.drawText(line,48,y,text);y+=title?30:heading?24:18;rest=rest.substring(count);
                    }
                }
                y+=4;
            }
            if(page!=null){footer(canvas,number);pdf.finishPage(page);}
            if(!charts.isEmpty()){
                page=pdf.startPage(new PdfDocument.PageInfo.Builder(595,842,++number).create());canvas=page.getCanvas();float chartY=50;
                for(Reports.WeightSeries series:charts){
                    text.setTextSize(16);text.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));canvas.drawText(series.title(),48,chartY,text);canvas.save();canvas.translate(48,chartY+18);ReportView.WeightChart.drawPlot(canvas,499,260,series,Color.rgb(100,114,103),Color.rgb(39,99,78));canvas.restore();chartY+=360;
                }
                footer(canvas,number);pdf.finishPage(page);
            }
            pdf.writeTo(output);
        } finally {pdf.close();}
    }
    static void footer(Canvas canvas,int page){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setTextSize(9);p.setColor(Color.GRAY);canvas.drawText("左左日记  ·  "+page,48,815,p);}
}
