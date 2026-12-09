/******************************************************************************
 * File: app.c
 * Module: Application logic
 * Description: Executes commands, builds the messages for the phone,
 *              decides the temperature alarm.
 * Author: Ahmedhh
 * Date: December 2, 2026
 ******************************************************************************/
 
#include "app.h"
#include "protocol.h"
#include "relay.h"
#include "door.h"
#include "bluetooth.h"
 
/******************************************************************************
 *                              State                                          *
 ******************************************************************************/
 
static int16_t limitC;          /* Temperature limit in whole degrees      */
static int16_t lastTemp;        /* Last temperature in tenths              */
static uint8_t alarmOn;         /* 1 while temperature is above the limit  */
static uint8_t door;            /* DOOR_OPEN or DOOR_CLOSED                */
 
/******************************************************************************
 *                          Helper Functions                                   *
 ******************************************************************************/
 
/*
 * CopyText
 * Copies src to dst and returns a pointer to the end of dst (the '\0').
 */
static char *CopyText(char *dst, const char *src)
{
    while (*src != '\0')
    {
        *dst = *src;
        dst++;
        src++;
    }
    *dst = '\0';
    return dst;
}
 
/*
 * SendKeyValue
 * Sends "<key><value>", e.g. SendKeyValue("TEMP:", "27.5") -> "TEMP:27.5"
 */
static void SendKeyValue(const char *key, const char *value)
{
    char msg[BT_LINE_MAX + 8];
    CopyText(CopyText(msg, key), value);
    BT_SendLine(msg);
}
 
/*
 * IntToText
 * Writes a whole number (may be negative) as text.
 */
static void IntToText(int16_t value, char *out)
{
    char temp[6];
    uint8_t i = 0;
    uint8_t j = 0;
 
    if (value < 0)
    {
        out[j++] = '-';
        value = (int16_t)(-value);
    }
    do
    {
        temp[i++] = (char)('0' + (value % 10));
        value = (int16_t)(value / 10);
    } while (value > 0);
 
    while (i > 0)
    {
        out[j++] = temp[--i];
    }
    out[j] = '\0';
}
 
/*
 * UpdateAlarm
 * Alarm = 1 when temperature > limit. Sends ALARM only when it changes.
 */
static void UpdateAlarm(void)
{
    uint8_t newAlarm = (lastTemp > (int16_t)(limitC * 10)) ? 1 : 0;
 
    if (newAlarm != alarmOn)
    {
        alarmOn = newAlarm;
        BT_SendLine(alarmOn ? "ALARM:1" : "ALARM:0");
    }
}
 
/******************************************************************************
 *                          Function Implementations                           *
 ******************************************************************************/
 
void App_Init(uint8_t doorState)
{
    limitC = APP_DEFAULT_LIMIT;
    lastTemp = 0;
    alarmOn = 0;
    door = doorState;
}
 
void App_FormatTenths(int16_t tenths, char *out)
{
    char *p = out;
 
    if (tenths < 0)
    {
        *p++ = '-';
        tenths = (int16_t)(-tenths);
    }
    IntToText((int16_t)(tenths / 10), p);   /* whole degrees */
    while (*p != '\0')
    {
        p++;
    }
    *p++ = '.';
    *p++ = (char)('0' + (tenths % 10));     /* one decimal   */
    *p = '\0';
}
 
void App_HandleLine(const char *line)
{
    Command cmd = Protocol_Parse(line);
    char text[8];
 
    switch (cmd.type)
    {
        case CMD_LAMP:
            Relay_Set(RELAY_LAMP, (uint8_t)cmd.value);
            SendKeyValue("ACK:", line);
            break;
 
        case CMD_PLUG:
            Relay_Set(RELAY_PLUG, (uint8_t)cmd.value);
            SendKeyValue("ACK:", line);
            break;
 
        case CMD_LIMIT:
            limitC = cmd.value;
            SendKeyValue("ACK:", line);
            UpdateAlarm();                    /* new limit may change the alarm */
            break;
 
        case CMD_STATUS:
            BT_SendLine(Relay_Get(RELAY_LAMP) ? "LAMP:1" : "LAMP:0");
            BT_SendLine(Relay_Get(RELAY_PLUG) ? "PLUG:1" : "PLUG:0");
            BT_SendLine(door == DOOR_OPEN ? "DOOR:OPEN" : "DOOR:CLOSED");
            App_FormatTenths(lastTemp, text);
            SendKeyValue("TEMP:", text);
            BT_SendLine(alarmOn ? "ALARM:1" : "ALARM:0");
            break;
 
        default:
            SendKeyValue("ERR:", line);       /* optional: helps debugging */
            break;
    }
}
 
void App_OnDoorChange(uint8_t doorState)
{
    door = doorState;
    BT_SendLine(door == DOOR_OPEN ? "DOOR:OPEN" : "DOOR:CLOSED");
}
 
void App_OnTemperature(int16_t tempTenths)
{
    char text[8];
 
    lastTemp = tempTenths;
    App_FormatTenths(tempTenths, text);
    SendKeyValue("TEMP:", text);
    UpdateAlarm();
}
 
uint8_t App_GetAlarm(void)
{
    return alarmOn;
}
 
int16_t App_GetLimit(void)
{
    return limitC;
}
 