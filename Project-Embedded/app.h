/******************************************************************************
 * File: app.h
 * Module: Application logic
 * Description: Executes commands, builds the messages for the phone,
 *              decides the temperature alarm.
 * Author: Ahmedhh
 * Date: December 2, 2026
 ******************************************************************************/
 
#ifndef APP_H_
#define APP_H_
 
#include <stdint.h>
 
#define APP_DEFAULT_LIMIT   30      /* Degrees C until the app sends LIMIT */
 
/* Resets the state: relays off, limit = 30, no alarm */
void App_Init(uint8_t doorState);
 
/* One full line arrived from the phone (e.g. "LAMP:1") */
void App_HandleLine(const char *line);
 
/* The debounced door state changed: sends DOOR:OPEN / DOOR:CLOSED */
void App_OnDoorChange(uint8_t doorState);
 
/* Called every second: sends TEMP:xx.x and ALARM:x when it changes */
void App_OnTemperature(int16_t tempTenths);
 
/* Writes tenths as text: 275 -> "27.5", -12 -> "-1.2" */
void App_FormatTenths(int16_t tenths, char *out);
 
/* Current alarm state (1 above the limit) and limit */
uint8_t App_GetAlarm(void);
int16_t App_GetLimit(void);
 
#endif /* APP_H_ */