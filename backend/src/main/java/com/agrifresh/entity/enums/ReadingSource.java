package com.agrifresh.entity.enums;

/** Where an environmental reading came from. No physical sensors are required by the system;
 *  SENSOR is reserved for a future optional integration and is not used in the MVP. */
public enum ReadingSource {
    MANUAL,
    WEATHER_API,
    SENSOR
}
