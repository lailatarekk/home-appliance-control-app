/******************************************************************************
 * File: systick.c
 * Module: SysTick (System Timer)
 * Description: 1 ms interrupt time base + a "one second passed" flag
 * Author: Ahmedhh
 * Date: December 3, 2026
 ******************************************************************************/
 
#include "systick.h"
#include "tm4c123gh6pm.h"
 
static volatile uint32_t msTicks = 0;      /* counts milliseconds            */
static volatile uint8_t secondFlag = 0;    /* set by the ISR every 1000 ms   */
 
/*
 * SysTick_Init
 * RELOAD = 16000 - 1 -> one interrupt every 1 ms at 16 MHz.
 * CTRL = 0x07 -> ENABLE | TICKINT | CLK_SRC (system clock)
 */
void SysTick_Init(void)
{
    NVIC_ST_CTRL_R = 0;                         /* Disable during setup */
    NVIC_ST_RELOAD_R = SYSTICK_RELOAD_1MS - 1;  /* 1 ms period          */
    NVIC_ST_CURRENT_R = 0;                      /* Clear current value  */
    NVIC_ST_CTRL_R = 0x07;                      /* Enable + interrupt   */
}
 
/*
 * SystickHandler
 * Called by the hardware every 1 ms.
 */
void SystickHandler(void)
{
    msTicks++;
    if ((msTicks % 1000) == 0)
    {
        secondFlag = 1;
    }
}
 
uint32_t Millis(void)
{
    return msTicks;
}
 
/*
 * SysTick_SecondElapsed
 * Read-and-clear: the main loop sees each second exactly once.
 */
uint8_t SysTick_SecondElapsed(void)
{
    if (secondFlag)
    {
        secondFlag = 0;
        return 1;
    }
    return 0;
}