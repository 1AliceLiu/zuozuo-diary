package com.zuozuo.diary;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.DayOfWeek;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

public final class Reports {
    public static final String ENERGY_SOURCE="https://www.aaha.org/wp-content/uploads/2021/06/new-2021-aaha-nutrition-and-weight-management-guidelines-with-ref.pdf";
    public static final String ENERGY_GUIDE="依据 AAHA 2021：RER = 70 × 体重(kg)^0.75；生长期猫参考 2.5 × RER，已绝育成猫 1.2 × RER，未绝育成猫 1.4 × RER。年龄由生日计算，体重采用当天及之前最近的记录。\n\n仅为健康、非孕哺乳猫的起点估算，不能仅凭年龄体重确定理想摄入。幼猫尤其绝育后需结合增长和体况复核，不追求减脂缺口。可在档案中填写兽医确定的目标。差额只相对已记录摄入，漏记会影响结果，也不是测得的真实能量收支。";
    public static class DailyEnergy {
        public LocalDate day, weightDate;
        public long ageMonths=-1;
        public String weight="", basis="", unavailable="";
        public boolean kitten,manual;
        public int items,knownItems,offeredItems;
        public BigDecimal target,gap,offered=BigDecimal.ZERO,intake=BigDecimal.ZERO;
    }
    public static class Summary {
        public LocalDate start, end;
        public int days, coveredDays, foodDays, meals;
        public int foodItems, calorieItems, intakeCalorieItems;
        public BigDecimal expense = BigDecimal.ZERO;
        public BigDecimal offeredKcal=BigDecimal.ZERO, intakeKcal=BigDecimal.ZERO;
        public Map<String, BigDecimal> offered = new LinkedHashMap<>(), knownIntake = new LinkedHashMap<>();
        public List<Models.Entry> entries = new ArrayList<>();
        public List<DailyEnergy> daily = new ArrayList<>();
    }
    public static LocalDate start(LocalDate date, boolean monthly) {
        return monthly ? date.withDayOfMonth(1) : date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
    static void add(Map<String,BigDecimal> map, String key, BigDecimal value) { map.put(key, map.containsKey(key) ? map.get(key).add(value) : value); }
    public static Summary summarize(Models.Data data, String petId, LocalDate anchor, boolean monthly, LocalDate today) {
        Summary s = new Summary(); s.start = start(anchor, monthly); s.end = monthly ? s.start.plusMonths(1).minusDays(1) : s.start.plusDays(6);
        LocalDate through = s.end.isAfter(today) ? today : s.end;
        s.days = Math.max(0, (int)ChronoUnit.DAYS.between(s.start, through) + 1);
        Set<LocalDate> days = new HashSet<>(), foodDays = new HashSet<>();
        for (Models.Entry e : data.entries) {
            if (!e.petId.equals(petId)) continue;
            LocalDate day = LocalDateTime.parse(e.at).toLocalDate();
            if (day.isBefore(s.start) || day.isAfter(through)) continue;
            s.entries.add(e); days.add(day);
            if (e.type.equals("饮食")) {
                s.meals++; foodDays.add(day);
                for (Models.Food f : e.foods) {
                    if(!f.category.equals("饮水")) {
                        s.foodItems++;
                        BigDecimal offeredKcal=Models.calories(f,false), intakeKcal=Models.calories(f,true);
                        if(offeredKcal!=null) {s.calorieItems++;s.offeredKcal=s.offeredKcal.add(offeredKcal);}
                        if(intakeKcal!=null) {s.intakeCalorieItems++;s.intakeKcal=s.intakeKcal.add(intakeKcal);}
                    }
                    BigDecimal factor = f.unit.equals("千克") ? new BigDecimal("1000") : BigDecimal.ONE;
                    String key = f.category + " · " + (f.unit.equals("千克") ? "克" : f.unit);
                    BigDecimal amount = Models.number(f.amount, true).multiply(factor); add(s.offered, key, amount);
                    if (!f.leftover.isEmpty()) add(s.knownIntake, key, amount.subtract(Models.number(f.leftover, false).multiply(factor)));
                }
            }
            if ((e.type.equals("就医") || e.type.equals("用药")) && !e.get("费用").isEmpty()) s.expense = s.expense.add(Models.number(e.get("费用"), false));
        }
        s.coveredDays = days.size(); s.foodDays = foodDays.size();
        Collections.sort(s.entries, (a,b) -> b.at.compareTo(a.at));
        if(data.pet(petId)!=null) for(LocalDate day=s.start;!day.isAfter(through);day=day.plusDays(1))s.daily.add(dailyEnergy(data,petId,day));
        return s;
    }
    public static DailyEnergy dailyEnergy(Models.Data data,String petId,LocalDate day) {
        DailyEnergy result=new DailyEnergy();result.day=day;Models.Entry latest=null;
        for(Models.Entry e:data.entries) {
            if(!e.petId.equals(petId))continue;
            LocalDate date=LocalDateTime.parse(e.at).toLocalDate();
            if(e.type.equals("体重") && !date.isAfter(day) && (latest==null || e.at.compareTo(latest.at)>=0))latest=e;
            if(!e.type.equals("饮食") || !date.equals(day))continue;
            for(Models.Food f:e.foods) {
                if(f.category.equals("饮水"))continue;
                result.items++;
                BigDecimal offered=Models.calories(f,false),intake=Models.calories(f,true);
                if(offered!=null){result.offeredItems++;result.offered=result.offered.add(offered);}
                if(intake!=null){result.knownItems++;result.intake=result.intake.add(intake);}
            }
        }
        if(latest!=null){result.weight=latest.get("体重(kg)");result.weightDate=LocalDateTime.parse(latest.at).toLocalDate();}
        Models.Pet pet=data.pet(petId);
        if(pet==null || !pet.species.equals("猫")){result.unavailable="自动目标目前仅支持猫";return result;}
        if(!pet.birthday.isEmpty() && !LocalDate.parse(pet.birthday).isAfter(day))result.ageMonths=ChronoUnit.MONTHS.between(LocalDate.parse(pet.birthday),day);
        result.kitten=result.ageMonths>=0 && result.ageMonths<12;
        if(!pet.dailyKcal.isEmpty()){result.target=Models.number(pet.dailyKcal,true);result.manual=true;result.basis="使用档案中的兽医目标（手动填写）";}
        else if(result.ageMonths<0)result.unavailable="请填写生日或估计生日，且不能晚于所选日期";
        else if(result.ageMonths<2)result.unavailable="未满 2 月龄，请由兽医单独规划";
        else if(latest==null)result.unavailable="请先记录一次实际体重";
        else {
            double kg=Models.number(result.weight,true).doubleValue();
            if(kg<0.2 || kg>20)result.unavailable="体重超出自动估算范围（0.2–20 kg），请核对单位或咨询兽医";
            else if(!result.kitten && pet.neutered.equals("未设置"))result.unavailable="请在猫咪档案中选择绝育状态";
            else {
                double factor=result.kitten?2.5:pet.neutered.equals("已绝育")?1.2:1.4;
                result.target=BigDecimal.valueOf(70*Math.pow(kg,.75)*factor);
                result.basis=(result.kitten?"生长期":pet.neutered+"成猫")+"参考 · RER × "+factor;
            }
        }
        if(result.target!=null && result.items>0 && result.knownItems==result.items)result.gap=result.target.subtract(result.intake);
        return result;
    }
    public static String dailySummary(DailyEnergy e) {
        String target=e.target==null?"每日目标：待补充资料（"+e.unavailable+"）":"每日目标："+Models.kcal(e.target)+" kcal · "+e.basis;
        String info=e.weightDate==null?"":"\n体重 "+e.weight+" kg（"+e.weightDate+"）"+(e.ageMonths<0?"":" · "+e.ageMonths+" 月龄");
        if(e.weightDate!=null && ChronoUnit.DAYS.between(e.weightDate,e.day)>=7)info+=" · 建议更新称重";
        String intake=e.knownItems==0?"暂无可计算数据":Models.kcal(e.intake)+" kcal";
        String offered=e.offeredItems==0?"暂无可计算数据":Models.kcal(e.offered)+" kcal";
        String gap=e.gap==null?"暂不计算（"+(e.target==null?"目标未确定":e.items==0?"还没有饮食记录":"摄入记录不完整")+"）":Models.kcal(e.gap)+" kcal（"+(e.gap.signum()>0?"尚差 "+Models.kcal(e.gap):e.gap.signum()<0?"超出 "+Models.kcal(e.gap.abs()):"已达目标")+"）";
        return target+info+"\n已记录投喂："+offered+"\n已记录摄入："+intake+"（"+e.knownItems+"/"+e.items+" 项可计算）\n热量差额（目标−摄入）："+gap;
    }
    public static String title(Models.Entry e) {
        if (e.type.equals("饮食")) {
            List<String> items = new ArrayList<>();
            for (Models.Food f : e.foods) items.add(f.name + " " + f.amount + f.unit);
            return String.join("、", items);
        }
        if (e.type.equals("体重")) return e.get("体重(kg)") + " kg";
        String key = e.type.equals("驱虫") ? "产品" : e.type.equals("用药") ? "药品" : e.type.equals("就医") ? "就诊原因" : "食欲";
        return e.get(key).isEmpty() ? e.type + "记录" : e.get(key);
    }
    public static Map<String,BigDecimal> foodTotals(Summary s) {
        Map<String,BigDecimal> totals=new LinkedHashMap<>();
        for(Models.Entry e:s.entries)if(e.type.equals("饮食"))for(Models.Food f:e.foods){
            String unit=f.unit.equals("千克")?"克":f.unit;
            BigDecimal amount=Models.number(f.amount,true).multiply(f.unit.equals("千克")?new BigDecimal("1000"):BigDecimal.ONE);
            add(totals,f.category+" · "+f.name+" · "+unit,amount);
        }
        return totals;
    }
    public static final class WeightSeries {
        public final LocalDate start,end;
        public final List<Models.Entry> entries=new ArrayList<>();
        public WeightSeries(LocalDate start,LocalDate end){this.start=start;this.end=end;}
        public String title(){return start.getYear()+" 年"+(start.getMonthValue()==end.getMonthValue()?" "+start.getMonthValue()+" 月":"全年")+"体重";}
    }
    public static WeightSeries weightSeries(Models.Data data,String petId,LocalDate start,LocalDate end) {
        WeightSeries series=new WeightSeries(start,end);
        for(Models.Entry e:data.entries)if(e.petId.equals(petId)&&e.type.equals("体重")){
            LocalDate date=LocalDateTime.parse(e.at).toLocalDate();
            if(!date.isBefore(start)&&!date.isAfter(end))series.entries.add(e);
        }
        series.entries.sort((a,b)->a.at.compareTo(b.at));return series;
    }
    public static List<String> lines(Summary s, boolean costs, boolean notes) {
        List<String> lines = new ArrayList<>();
        lines.add(s.start + " 至 " + s.end);
        lines.add("未记录日期不代表没有喂食或照护。当前周期仅统计截至今天的记录。");
        lines.add("【饮食投喂量】");
        if (s.offered.isEmpty()) lines.add("暂无饮食记录");
        for (Map.Entry<String,BigDecimal> v : foodTotals(s).entrySet()) lines.add(v.getKey() + "：" + Models.fmt(v.getValue()));
        if (!s.knownIntake.isEmpty()) {
            lines.add("【已知摄入量（仅包含填写剩余量的食物）】");
            for (Map.Entry<String,BigDecimal> v : s.knownIntake.entrySet()) lines.add(v.getKey() + "：" + Models.fmt(v.getValue()));
        }
        Map<String,Integer> count = new LinkedHashMap<>();
        for (Models.Entry e : s.entries) count.put(e.type, count.containsKey(e.type) ? count.get(e.type) + 1 : 1);
        lines.add("【记录摘要】");
        for (Map.Entry<String,Integer> v : count.entrySet()) lines.add(v.getKey() + "：" + v.getValue() + " 条");
        if (costs) lines.add("已填写医疗费用：¥ " + s.expense.setScale(2).toPlainString());
        lines.add("【原始记录】");
        for (Models.Entry e : s.entries) {
            lines.add((e.type.equals("饮食")?"投放时间 ":"")+e.at.replace('T', ' ') + "  " + e.type + " · " + title(e));
            for (Map.Entry<String,String> v : e.details.entrySet()) {
                if (v.getValue().isEmpty() || (!costs && v.getKey().equals("费用"))) continue;
                lines.add("  " + v.getKey() + "：" + v.getValue());
            }
            if (e.type.equals("饮食")) for (Models.Food f : e.foods) {
                lines.add("  " + f.category + " / " + f.name + "：投喂 " + f.amount + f.unit + (f.leftover.isEmpty() ? "；剩余量未记录" : "；剩余 " + f.leftover + f.unit));
                lines.add("  "+Models.energyLabel(f)+"；"+Models.calorieText(f));
            }
            if (notes && !e.note.isEmpty()) lines.add("  备注：" + e.note);
            if (!e.photos.isEmpty()) lines.add("  附件照片 " + e.photos.size() + " 张（在应用内查看）");
        }
        return lines;
    }
}
