package com.zuozuo.diary;

import java.util.*;
import java.time.*;
import java.math.BigDecimal;

public final class Models {
    public static String id() { return UUID.randomUUID().toString(); }
    public static class Pet {
        public String id = Models.id(), name = "", species = "猫", breed = "", sex = "未知", birthday = "", adopted = "";
        public String neutered = "未设置", dailyKcal = "";
    }
    public static class Food {
        public String name = "", category = "主粮", unit = "克", amount = "", leftover = "";
        public String energy = "", energyUnit = "kcal/kg", portionGrams = "";
    }
    public static class Entry {
        public String id = Models.id(), petId = "", type = "饮食", at = LocalDateTime.now().withSecond(0).withNano(0).toString(), note = "", reminderId = "";
        public Map<String, String> details = new LinkedHashMap<>();
        public List<Food> foods = new ArrayList<>();
        public List<String> photos = new ArrayList<>();
        public String get(String key) { return details.containsKey(key) ? details.get(key) : ""; }
    }
    public static class Reminder {
        public String id = Models.id(), petId = "", type = "驱虫", title = "", due = "", repeat = "不重复", status = "待办", note = "", lastNotified = "";
    }
    public static class Preset extends Food { public String id = Models.id(), petId = ""; }
    public static class Data {
        public List<Pet> pets = new ArrayList<>();
        public List<Entry> entries = new ArrayList<>();
        public List<Reminder> reminders = new ArrayList<>();
        public List<Preset> presets = new ArrayList<>();
        public Pet pet(String id) { for (Pet p : pets) if (p.id.equals(id)) return p; return null; }
    }
    public static final String[] TYPES = {"饮食", "驱虫", "就医", "用药", "体重", "状态"};
    public static final String[] UNITS = {"克", "千克", "毫升", "袋", "罐", "个"};
    public static final String[] CATEGORIES = {"主粮", "湿粮", "零食", "饮水", "其他"};
    public static final String[] ENERGY_UNITS = {"kcal/kg", "kcal/100g", "kJ/100g", "kcal/份"};
    public static final String[] REPEATS = {"不重复", "每天", "每周", "每月"};
    public static final String[] REMINDER_TYPES = {"驱虫", "就医", "用药", "体重"};
    public static final String[] NEUTERED = {"未设置", "已绝育", "未绝育"};
    public static void require(boolean ok, String message) { if (!ok) throw new IllegalArgumentException(message); }
    public static BigDecimal number(String value, boolean positive) {
        try {
            require(value != null && value.matches("[0-9]{1,9}(\\.[0-9]{1,4})?"), "请输入有效数字，最多 4 位小数");
            BigDecimal n = new BigDecimal(value);
            require(positive ? n.signum() > 0 : n.signum() >= 0, "数值必须" + (positive ? "大于零" : "不小于零"));
            return n;
        } catch (NumberFormatException e) { throw new IllegalArgumentException("数字格式不正确"); }
    }
    public static String fmt(BigDecimal n) { return n.stripTrailingZeros().toPlainString(); }
    public static String kcal(BigDecimal n) { return fmt(n.setScale(2,java.math.RoundingMode.HALF_UP)); }
    public static void copyFood(Food from, Food to) {
        to.name=from.name; to.category=from.category; to.unit=from.unit; to.amount=from.amount; to.leftover=from.leftover;
        to.energy=from.energy; to.energyUnit=from.energyUnit; to.portionGrams=from.portionGrams;
    }
    public static BigDecimal energyPerGram(Food f) {
        choice(f.energyUnit,ENERGY_UNITS);
        if(f.energy.isEmpty()) return null;
        BigDecimal energy=number(f.energy,true), divisor;
        require(energy.compareTo(new BigDecimal("0.01"))>=0 && energy.compareTo(new BigDecimal("100000"))<=0,"包装热量须在 0.01–100000 之间");
        if(f.energyUnit.equals("kcal/kg")) divisor=new BigDecimal("1000");
        else if(f.energyUnit.equals("kcal/100g")) divisor=new BigDecimal("100");
        else if(f.energyUnit.equals("kJ/100g")) divisor=new BigDecimal("418.4");
        else { divisor=number(f.portionGrams,true); require(divisor.compareTo(new BigDecimal("0.1"))>=0 && divisor.compareTo(new BigDecimal("10000"))<=0,"每份净重须在 0.1–10000 克之间"); }
        BigDecimal result=energy.divide(divisor,java.math.MathContext.DECIMAL128);
        require(result.compareTo(BigDecimal.TEN)<=0,"每克热量超过 10 kcal，请核对包装热量、单位和每份净重");
        return result;
    }
    public static BigDecimal calories(Food f,boolean intake) {
        BigDecimal density=energyPerGram(f);
        if(density==null || !(f.unit.equals("克") || f.unit.equals("千克")) || (intake && f.leftover.isEmpty())) return null;
        BigDecimal amount=number(f.amount,true);
        if(intake) { BigDecimal left=number(f.leftover,false); require(left.compareTo(amount)<=0,"剩余量不能超过投喂量"); amount=amount.subtract(left); }
        return amount.multiply(f.unit.equals("千克")?new BigDecimal("1000"):BigDecimal.ONE).multiply(density);
    }
    public static String energyLabel(Food f) {
        return f.energy.isEmpty()?"热量未填写":f.energy+" "+f.energyUnit+(f.energyUnit.equals("kcal/份")?"（每份 "+f.portionGrams+" 克）":"");
    }
    public static String calorieText(Food f) {
        BigDecimal offered=calories(f,false), intake=calories(f,true);
        String eaten=f.leftover.isEmpty()?"已吃量未知":("已吃 "+fmt(number(f.amount,true).subtract(number(f.leftover,false)))+f.unit);
        if(offered==null) return eaten+"；"+(f.energy.isEmpty()?"填写包装热量后可计算卡路里":"请用克或千克记录投喂量以计算卡路里");
        return "投喂热量 "+kcal(offered)+" kcal；"+eaten+(intake==null?"（请填写剩余量）":" · 摄入 "+kcal(intake)+" kcal");
    }
    static void text(String s, int max, String field) { require(s != null && s.length() <= max, field + "内容过长"); }
    static void choice(String s, String[] choices) { require(Arrays.asList(choices).contains(s), "不支持的选项：" + s); }
    static void identifier(String id, Set<String> used) { require(id != null && id.matches("[A-Za-z0-9-]{1,80}") && used.add(id), "记录标识无效或重复"); }
    static void date(String s, boolean optional) {
        if (optional && s.isEmpty()) return;
        try { LocalDate d = LocalDate.parse(s); require(d.getYear() >= 1900 && d.getYear() <= 2100, "日期超出范围"); }
        catch (java.time.format.DateTimeParseException e) { throw new IllegalArgumentException("日期格式应为 YYYY-MM-DD"); }
    }
    static void time(String s) {
        try { LocalDateTime d = LocalDateTime.parse(s); date(d.toLocalDate().toString(), false); }
        catch (java.time.format.DateTimeParseException e) { throw new IllegalArgumentException("日期时间格式不正确"); }
    }
    static void food(Food f) {
        text(f.name, 160, "食物名称"); require(!f.name.trim().isEmpty(), "请填写食物名称");
        choice(f.category, CATEGORIES); choice(f.unit, UNITS);
        BigDecimal amount = number(f.amount, true);
        if (!f.leftover.isEmpty()) require(number(f.leftover, false).compareTo(amount) <= 0, "剩余量不能超过投喂量");
        text(f.energy,20,"包装热量"); text(f.portionGrams,20,"每份净重");
        if(f.energyUnit.equals("kcal/份") && !f.portionGrams.isEmpty()) number(f.portionGrams,true);
        energyPerGram(f);
    }
    public static void validate(Data data) {
        require(data.pets.size() <= 100 && data.entries.size() <= 100000 && data.reminders.size() <= 10000 && data.presets.size() <= 10000, "记录数量超过当前版本上限");
        Set<String> ids = new HashSet<>(), pets = new HashSet<>();
        for (Pet p : data.pets) {
            identifier(p.id, ids); pets.add(p.id); text(p.name, 80, "宠物名字"); require(!p.name.trim().isEmpty(), "请填写宠物名字");
            text(p.species, 40, "种类"); text(p.breed, 80, "品种"); text(p.sex, 20, "性别"); date(p.birthday, true); date(p.adopted, true);
            choice(p.neutered,NEUTERED);text(p.dailyKcal,20,"每日热量目标");
            if(!p.dailyKcal.isEmpty()) {BigDecimal target=number(p.dailyKcal,true);require(target.compareTo(new BigDecimal("10"))>=0 && target.compareTo(new BigDecimal("2000"))<=0,"每日热量目标须在 10–2000 kcal 之间");}
        }
        for (Entry e : data.entries) {
            identifier(e.id, ids); require(pets.contains(e.petId), "记录关联的宠物不存在"); choice(e.type, TYPES); time(e.at); text(e.note, 10000, "备注"); text(e.reminderId, 160, "提醒标识");
            require(e.details.size() <= 30 && e.photos.size() <= 12 && e.foods.size() <= 30, "单条记录内容过多");
            for (Map.Entry<String,String> v : e.details.entrySet()) { text(v.getKey(), 80, "字段"); text(v.getValue(), 10000, "内容"); }
            for (String photo : e.photos) require(photo.matches("[A-Za-z0-9-]{1,80}\\.jpg"), "照片路径无效");
            if (e.type.equals("饮食")) { require(!e.foods.isEmpty(), "至少添加一种食物"); for (Food f : e.foods) food(f); }
            if (e.type.equals("体重")) number(e.get("体重(kg)"), true);
            if (!e.get("费用").isEmpty()) { BigDecimal cost = number(e.get("费用"), false); require(cost.scale() <= 2, "费用最多填写两位小数"); }
        }
        for (Reminder r : data.reminders) {
            identifier(r.id, ids); require(pets.contains(r.petId), "提醒关联的宠物不存在");
            choice(r.type, REMINDER_TYPES); choice(r.repeat, REPEATS); choice(r.status, new String[]{"待办", "已完成", "已跳过"});
            text(r.title, 160, "提醒标题"); require(!r.title.trim().isEmpty(), "请填写提醒事项"); time(r.due); text(r.note, 10000, "提醒备注"); text(r.lastNotified, 80, "通知时间");
        }
        for (Preset p : data.presets) { identifier(p.id, ids); require(pets.contains(p.petId), "常用食物关联的宠物不存在"); food(p); }
    }
    public static String nextDue(String due, String repeat) {
        LocalDateTime d = LocalDateTime.parse(due);
        if (repeat.equals("每天")) return d.plusDays(1).toString();
        if (repeat.equals("每周")) return d.plusWeeks(1).toString();
        if (repeat.equals("每月")) return d.plusMonths(1).toString();
        return due;
    }
    public static void advance(Reminder r, String now, String status) {
        if (r.repeat.equals("不重复")) r.status = status;
        else {
            do { r.due = nextDue(r.due, r.repeat); } while (!LocalDateTime.parse(r.due).isAfter(LocalDateTime.parse(now)));
            r.lastNotified = "";
        }
    }
    public static Entry complete(Data data, Reminder r, String now) {
        require(!r.type.equals("体重"),"称重提醒须填写实际体重后完成");
        if (!r.status.equals("待办") || LocalDateTime.parse(r.due).isAfter(LocalDateTime.parse(now))) return null;
        String occurrence = r.id + "@" + r.due;
        for (Entry e : data.entries) if (e.reminderId.equals(occurrence)) return null;
        Entry e = new Entry(); e.petId = r.petId; e.type = r.type; e.at = now; e.note = r.note; e.reminderId = occurrence;
        e.details.put(r.type.equals("驱虫") ? "产品" : r.type.equals("用药") ? "药品" : "就诊原因", r.title);
        data.entries.add(e); advance(r, now, "已完成"); return e;
    }
    public static Reminder weeklyWeight(String petId,String now) {
        Reminder r=new Reminder();r.petId=petId;r.type="体重";r.title="每周称重";r.repeat="每周";
        r.due=LocalDateTime.parse(now).toLocalDate().plusWeeks(1).atTime(9,0).toString();return r;
    }
    public static Entry completeWeight(Data data,Reminder r,String expectedDue,String now,String weight) {
        require(r.type.equals("体重"),"不是称重提醒");number(weight,true);
        if(!r.status.equals("待办") || !r.due.equals(expectedDue) || LocalDateTime.parse(r.due).isAfter(LocalDateTime.parse(now))) return null;
        String occurrence=r.id+"@"+r.due;
        for(Entry previous:data.entries)if(previous.reminderId.equals(occurrence))return null;
        Entry e=new Entry();e.petId=r.petId;e.type="体重";e.at=now;e.note=r.note;e.reminderId=occurrence;e.details.put("体重(kg)",weight);
        data.entries.add(e);advance(r,now,"已完成");return e;
    }
}
