/******************************************************************************
 * File: main.c
 * Project: Home Appliances Control (CSE322 Fall 2026)
 * Description: Bluetooth-controlled lamp and plug, door status, room
 *              temperature with limit alarm.
 *              Interrupts collect the events, the main loop handles them:
 *                UART1_Handler     -> received bytes into a ring buffer
 *                GPIOPortA_Handler -> the door moved (edge on PA4)
 *                SystickHandler    -> 1 ms tick, "one second passed" flag
 * Author: Ahmedhh
 * Date: December 3, 2026
 *
 * Pin map (same for every team):
 *   PA2 -> Lamp relay IN        PA3 -> Plug relay IN
 *   PA4 <- Door reed switch (other wire to GND, internal pull-up)
 *   PE3 <- LM35 OUT (AIN0)
 *   PB0 <- HC-05 TXD (U1Rx)     PB1 -> HC-05 RXD (U1Tx)
 *
 * Protocol: ASCII lines ending in '\n', 9600 baud
 *   App -> Board : LAMP:1/0  PLUG:1/0  LIMIT:n  STATUS?
 *   Board -> App : TEMP:27.5  DOOR:OPEN/CLOSED  ALARM:1/0  ACK:<command>
 ******************************************************************************/
 
#include <stdint.h>
#include "systick.h"
#include "relay.h"
#include "door.h"
#include "lm35.h"
#include "bluetooth.h"
#include "app.h"
 
int main(void)
{
    char line[BT_LINE_MAX];
 
    /* 1. Initialize drivers */
    SysTick_Init();
    Relay_Init();
    Door_Init();
    LM35_Init();
    BT_Init();
    __asm("  CPSIE I");                 /* Global interrupt enable */
 
    /* 2. Initialize the application and tell the phone the door state */
    App_Init(Door_GetState());
    App_OnDoorChange(Door_GetState());
 
    /* 3. Handle the events the interrupts collected */
    while (1)
    {
        /* A command line arrived? (bytes stored by UART1_Handler) */
        if (BT_ReadLine(line))
        {
            App_HandleLine(line);
        }
 
        /* The door moved? (edge seen by GPIOPortA_Handler) */
        if (Door_Update(Millis()))
        {
            App_OnDoorChange(Door_GetState());
        }
 
        /* One second passed? (flag set by SystickHandler) */
        if (SysTick_SecondElapsed())
        {
            App_OnTemperature(LM35_ReadTenths());
        }
 
        /* Sleep until the next interrupt (at most 1 ms) */
        __asm("  WFI");
    }
}