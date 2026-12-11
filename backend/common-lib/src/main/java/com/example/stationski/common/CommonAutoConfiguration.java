package com.example.stationski.common;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@Import({ApiExceptionHandler.class, InstanceController.class})
public class CommonAutoConfiguration {
}
