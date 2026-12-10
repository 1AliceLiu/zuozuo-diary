package com.zuozuo.diary;

import java.time.LocalDate;
import java.math.BigDecimal;

public final class CoreTest {
    static int checks;
    static void eq(Object actual, Object expected) {
        checks++;
        if (!String.valueOf(actual).equals(String.valueOf(expected))) throw new AssertionError("Expected " + expected + ", got " + actual);
    }
    static void rejects(Runnable f) {
        checks++;
        try { f.run(); } catch (IllegalArgumentException expected) { return; }
        throw new AssertionError("Invalid input accepted");
    }
    static Models.Data data() {
        Models.Data d = new Models.Data(); Models.Pet p = new Models.Pet(); p.id = "p1"; p.name = "左左"; d.pets.add(p); return d;
    }
    static Models.Entry meal(Models.Data d, String pet, String at, String unit, String amount, String leftover) {
        Models.Entry e = new Models.Entry(); e.petId = pet; e.at = at;
        Models.Food f = new Models.Food(); f.name = "主粮 A"; f.unit = unit; f.amount = amount; f.leftover = leftover; e.foods.add(f); d.entries.add(e); return e;
    }
    public static void main(String[] args) {
        eq(Reports.start(LocalDate.parse("2027-01-01"), false), "2026-12-28");
        eq(Reports.start(LocalDate.parse("2028-02-29"), true), "2028-02-01");
        Models.Data d = data();
        meal(d, "p1", "2026-11-09T08:00", "克", "0.1", "0");
        meal(d, "p1", "2026-11-09T18:00", "克", "0.2", "");
        meal(d, "p1", "2026-11-10T08:00", "千克", "0.05", "0.01");
        meal(d, "p1", "2026-11-10T18:00", "罐", "1", "");
        meal(d, "p2", "2026-11-10T08:00", "克", "999", "");
        meal(d, "p1", "2026-11-16T08:00", "克", "888", "");
        Reports.Summary s = Reports.summarize(d, "p1", LocalDate.parse("2026-11-12"), false, LocalDate.parse("2026-11-16"));
        eq(s.meals, 4); eq(s.coveredDays, 2); eq(s.foodDays, 2); eq(s.days, 7);
        eq(s.offered.get("主粮 · 克").compareTo(new BigDecimal("50.3")), 0);
        eq(s.offered.get("主粮 · 罐").compareTo(BigDecimal.ONE), 0);
        eq(s.knownIntake.get("主粮 · 克").compareTo(new BigDecimal("40.1")), 0);
        eq(Reports.summarize(data(), "p1", LocalDate.parse("2026-11-16"), false, LocalDate.parse("2026-11-16")).days, 1);
        eq(Reports.summarize(data(), "p1", LocalDate.parse("2028-02-15"), true, LocalDate.parse("2028-03-01")).days, 29);
        for (String cost : new String[]{"0.10", "0.20"}) {
            Models.Entry e = new Models.Entry(); e.type = "就医"; e.petId = "p1"; e.at = "2026-11-12T12:00"; e.details.put("费用", cost); d.entries.add(e);
        }
        eq(Reports.summarize(d, "p1", LocalDate.parse("2026-11-12"), false, LocalDate.parse("2026-11-16")).expense.compareTo(new BigDecimal("0.30")), 0);
        eq(Models.nextDue("2026-01-31T08:00", "每月"), "2026-02-28T08:00");
        eq(Models.nextDue("2026-12-31T08:00", "每天"), "2027-01-01T08:00");
        Models.Data valid = data(); Models.validate(valid);
        Models.Entry bad = meal(valid, "p1", "2026-11-09T08:00", "克", "-1", "");
        rejects(() -> Models.validate(valid)); bad.foods.get(0).amount = "20"; bad.foods.get(0).leftover = "21";
        rejects(() -> Models.validate(valid)); bad.foods.get(0).leftover = ""; bad.petId = "missing";
        rejects(() -> Models.validate(valid)); bad.petId = "p1"; bad.photos.add("../../outside.jpg");
        rejects(() -> Models.validate(valid)); bad.photos.clear(); bad.foods.get(0).amount = "NaN";
        rejects(() -> Models.validate(valid)); bad.foods.get(0).amount = "20"; Models.validate(valid);
        Models.Reminder r = new Models.Reminder(); r.petId = "p1"; r.title = "体外驱虫"; r.due = "2026-11-16T08:00"; valid.reminders.add(r);
        Models.Entry completed = Models.complete(valid, r, "2026-11-16T08:10");
        eq(completed.type, "驱虫"); eq(r.status, "已完成"); eq(valid.entries.size(), 2);
        Models.complete(valid, r, "2026-11-16T08:11"); eq(valid.entries.size(), 2);
        eq(Reports.summarize(data(), "p1", LocalDate.parse("2026-11-12"), false, LocalDate.parse("2026-11-16")).coveredDays, 0);
        calories();
        dailyEnergy();
        weightReminders();
        reportDetails();
        System.out.println("PASS " + checks + " core assertions");
    }
    static void calories() {
        Models.Data d=data(); Models.Entry e=meal(d,"p1","2026-11-16T08:30","克","50","10"); Models.Food f=e.foods.get(0);
        eq(Models.calories(f,false),null); f.energy="4000";
        eq(Models.kcal(Models.calories(f,false)),"200"); eq(Models.kcal(Models.calories(f,true)),"160");
        f.energy="400";f.energyUnit="kcal/100g";eq(Models.kcal(Models.calories(f,true)),"160");
        f.energy="1673.6";f.energyUnit="kJ/100g";eq(Models.kcal(Models.calories(f,true)),"160");
        f.energy="100";f.energyUnit="kcal/份";f.portionGrams="25";eq(Models.kcal(Models.calories(f,true)),"160");
        f.unit="千克";f.amount="0.05";f.leftover="0.01";eq(Models.kcal(Models.calories(f,true)),"160");
        f.unit="罐";f.amount="1";f.leftover="0";eq(Models.calories(f,true),null);
        f.unit="克";f.amount="50";f.leftover="";eq(Models.calories(f,true),null);
        f.leftover="50";eq(Models.kcal(Models.calories(f,true)),"0");
        f.leftover="10";Models.validate(d);
        f.portionGrams="0";rejects(()->Models.validate(d));f.portionGrams="25";
        f.energy="-1";rejects(()->Models.validate(d));f.energy="251";rejects(()->Models.validate(d));f.energy="100";
        f.energyUnit="unknown";rejects(()->Models.validate(d));f.energyUnit="kcal/份";
        f.leftover="51";rejects(()->Models.validate(d));f.leftover="10";
        meal(d,"p1","2026-11-16T09:00","克","20","0");
        Models.Food pending=meal(d,"p1","2026-11-16T10:00","克","30","").foods.get(0);pending.energy="2000";
        Models.Entry other=meal(d,"p2","2026-11-16T10:00","克","999","0");other.foods.get(0).energy="4000";
        Reports.Summary s=Reports.summarize(d,"p1",LocalDate.parse("2026-11-16"),false,LocalDate.parse("2026-11-16"));
        eq(s.foodItems,3);eq(s.calorieItems,2);eq(s.intakeCalorieItems,1);
        eq(Models.kcal(s.offeredKcal),"260");eq(Models.kcal(s.intakeKcal),"160");
        eq(Reports.lines(s,true,true).toString().contains("投放时间"),true);
        eq(Reports.lines(s,true,true).toString().contains("160 kcal"),true);
        eq(Reports.lines(s,true,true).toString().contains("已知摄入热量"),false);
        Models.Preset preset=new Models.Preset();Models.copyFood(f,preset);preset.energy="200";
        eq(f.energy,"100");eq(preset.energyUnit,"kcal/份");eq(preset.portionGrams,"25");
        f.portionGrams="0";f.energy="4000";f.energyUnit="kcal/kg";Models.food(f);
        eq(Models.kcal(Models.calories(f,true)),"160");
    }
    static Models.Entry weigh(Models.Data d,String pet,String at,String kg) {
        Models.Entry e=new Models.Entry();e.petId=pet;e.type="体重";e.at=at;e.details.put("体重(kg)",kg);d.entries.add(e);return e;
    }
    static void dailyEnergy() {
        Models.Data d=data();Models.Pet p=d.pet("p1");p.birthday="2026-03-17";p.neutered="已绝育";
        LocalDate date=LocalDate.parse("2026-11-17");
        eq(Reports.dailyEnergy(d,"p1",date).target,null);
        weigh(d,"p1","2026-11-10T08:00","3.5");
        weigh(d,"p1","2026-11-18T08:00","9");weigh(d,"p2","2026-11-17T08:00","8");
        Reports.DailyEnergy e=Reports.dailyEnergy(d,"p1",date);
        eq(e.ageMonths,8);eq(e.weight,"3.5");eq(e.kitten,true);
        eq(Math.abs(e.target.doubleValue()-70*Math.pow(3.5,.75)*2.5)<.001,true);
        eq(e.gap,null);
        Models.Food first=meal(d,"p1","2026-11-17T08:00","克","50","10").foods.get(0);first.energy="4000";
        Models.Food second=meal(d,"p1","2026-11-17T18:00","克","85","0").foods.get(0);second.energy="1000";
        Models.Food water=meal(d,"p1","2026-11-17T19:00","毫升","50","").foods.get(0);water.category="饮水";
        e=Reports.dailyEnergy(d,"p1",date);eq(Models.kcal(e.intake),"245");eq(Models.kcal(e.offered),"285");eq(e.items,2);eq(e.knownItems,2);
        eq(e.target.subtract(e.intake).compareTo(e.gap),0);
        p.dailyKcal="200";e=Reports.dailyEnergy(d,"p1",date);eq(Models.kcal(e.gap),"-45");eq(e.manual,true);
        second.leftover="";eq(Reports.dailyEnergy(d,"p1",date).gap,null);second.leftover="0";
        second.energy="";eq(Reports.dailyEnergy(d,"p1",date).gap,null);second.energy="1000";
        eq(Reports.dailyEnergy(d,"p1",date.minusDays(1)).gap,null);
        p.dailyKcal="";p.birthday="2025-11-17";e=Reports.dailyEnergy(d,"p1",date);
        eq(e.kitten,false);eq(Math.abs(e.target.doubleValue()-70*Math.pow(3.5,.75)*1.2)<.001,true);
        p.neutered="未绝育";eq(Math.abs(Reports.dailyEnergy(d,"p1",date).target.doubleValue()-70*Math.pow(3.5,.75)*1.4)<.001,true);
        p.neutered="未设置";eq(Reports.dailyEnergy(d,"p1",date).target,null);
        p.birthday="";eq(Reports.dailyEnergy(d,"p1",date).target,null);
        p.birthday="2026-11-18";eq(Reports.dailyEnergy(d,"p1",date).target,null);
        p.birthday="2026-10-17";eq(Reports.dailyEnergy(d,"p1",date).target,null);
        p.species="狗";p.dailyKcal="200";eq(Reports.dailyEnergy(d,"p1",date).target,null);
        p.species="猫";p.birthday="2026-03-17";p.dailyKcal="200";
        eq(Reports.lines(Reports.summarize(d,"p1",date,false,date),true,true).toString().contains("热量差额"),false);
        weigh(d,"p1","2026-11-10T08:00","3.6");eq(Reports.dailyEnergy(d,"p1",date).weight,"3.6");
        p.dailyKcal="";eq(Math.abs(Reports.dailyEnergy(d,"p1",date).target.doubleValue()-70*Math.pow(3.6,.75)*2.5)<.001,true);p.dailyKcal="200";
        d.entries.removeIf(x->x.petId.equals("p2"));Models.validate(d);
        p.dailyKcal="0";rejects(()->Models.validate(d));p.dailyKcal="200";
        p.neutered="猜测";rejects(()->Models.validate(d));
    }
    static void weightReminders() {
        Models.Data d=data();Models.Reminder r=Models.weeklyWeight("p1","2026-11-17T10:00");d.reminders.add(r);Models.validate(d);
        eq(r.type,"体重");eq(r.repeat,"每周");eq(r.due,"2026-11-24T09:00");
        String due=r.due;
        rejects(()->Models.complete(d,r,"2026-11-24T10:00"));eq(d.entries.size(),0);
        rejects(()->Models.completeWeight(d,r,due,"2026-11-24T10:00",""));eq(r.due,due);
        Models.Entry e=Models.completeWeight(d,r,due,"2026-11-24T10:00","3.6");
        eq(e.get("体重(kg)"),"3.6");eq(e.petId,"p1");eq(r.due,"2026-12-01T09:00");Models.validate(d);
        eq(Models.completeWeight(d,r,due,"2026-11-24T10:01","3.6"),null);eq(d.entries.size(),1);
        eq(Models.completeWeight(d,r,r.due,"2026-11-25T10:00","3.6"),null);
    }
    static void reportDetails(){
        Models.Data d=data();LocalDate day=LocalDate.parse("2028-02-29");
        meal(d,"p1","2028-02-01T08:00","克","10","");
        meal(d,"p1","2028-02-29T08:00","千克","0.05","");
        meal(d,"p1","2028-02-29T09:00","罐","2","");
        meal(d,"p1","2028-02-29T10:00","克","20","").foods.get(0).name="主粮 B";
        meal(d,"p2","2028-02-29T08:00","克","999","");
        meal(d,"p1","2028-03-01T08:00","克","999","");
        Reports.Summary s=Reports.summarize(d,"p1",day,true,day);java.util.Map<String,BigDecimal> totals=Reports.foodTotals(s);
        eq(totals.size(),3);eq(totals.get("主粮 · 主粮 A · 克").compareTo(new BigDecimal("60")),0);eq(totals.get("主粮 · 主粮 A · 罐"),new BigDecimal("2"));eq(totals.get("主粮 · 主粮 B · 克"),new BigDecimal("20"));
        eq(Reports.lines(s,true,true).toString().contains("主粮 A · 克：60"),true);eq(Reports.lines(s,true,true).toString().contains("每日目标"),false);
        weigh(d,"p1","2028-02-29T09:00","3.2");weigh(d,"p1","2028-02-01T08:00","3");weigh(d,"p1","2028-01-01T08:00","2.9");weigh(d,"p1","2028-12-31T23:59","4");weigh(d,"p1","2029-01-01T00:00","5");weigh(d,"p2","2028-02-20T08:00","9");
        Reports.WeightSeries month=Reports.weightSeries(d,"p1",day.withDayOfMonth(1),day);eq(month.entries.size(),2);eq(month.entries.get(0).get("体重(kg)"),"3");eq(month.entries.get(1).get("体重(kg)"),"3.2");
        eq(Reports.weightSeries(d,"p1",LocalDate.parse("2028-01-01"),LocalDate.parse("2028-12-31")).entries.size(),4);
        eq(Reports.weightSeries(d,"p1",LocalDate.parse("2027-01-01"),LocalDate.parse("2027-12-31")).entries.size(),0);
    }
}
