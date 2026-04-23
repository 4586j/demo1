package com.timelover.utils;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.nlf.calendar.Lunar;
import com.nlf.calendar.Solar;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Component
public class LunarUtils {

    /**
     * 计算距离下一个农历生日的天数
     */
    public long daysToNextLunarBirthday(int lunarMonth, int lunarDay) {
        LocalDate today = LocalDate.now();
        Solar todaySolar = Solar.fromYmd(today.getYear(), today.getMonthValue(), today.getDayOfMonth());
        Lunar todayLunar = todaySolar.getLunar();

        // 获取今年农历生日对应的公历日期
        Solar birthdaySolar = Lunar.fromYmd(today.getYear(), lunarMonth, lunarDay).getSolar();
        LocalDate birthday = LocalDate.of(
                birthdaySolar.getYear(),
                birthdaySolar.getMonth(),
                birthdaySolar.getDay()
        );

// 如果今年生日已过，取明年
        if (birthday.isBefore(today)) {
            birthdaySolar = Lunar.fromYmd(today.getYear() + 1, lunarMonth, lunarDay).getSolar();
            birthday = LocalDate.of(
                    birthdaySolar.getYear(),
                    birthdaySolar.getMonth(),
                    birthdaySolar.getDay()
            );
        }

        return ChronoUnit.DAYS.between(today, birthday);
    }

    /**
     * 公历转农历
     */
    public String solarToLunar(LocalDate solarDate) {
        Solar solar = Solar.fromYmd(solarDate.getYear(),
                solarDate.getMonthValue(), solarDate.getDayOfMonth());
        Lunar lunar = solar.getLunar();
        return lunar.getMonthInChinese() + "月" + lunar.getDayInChinese();
    }
}