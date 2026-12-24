package com.genaiacademy.common;

import com.genaiacademy.config.AppProperties;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.stereotype.Component;

@Component
public class Today {
    private final ZoneId zone;

    Today(AppProperties props) {
        this.zone = ZoneId.of(props.timeZone());
    }

    public LocalDate get() {
        return LocalDate.now(zone);
    }
}
