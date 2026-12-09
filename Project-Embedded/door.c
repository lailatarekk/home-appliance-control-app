/******************************************************************************
 * File: door.c
 * Module: Door HAL (Magnetic reed switch)
 * Description: Edge interrupt on PA4 + 50 ms debounce in the main loop.
 * Author: Ahmedhh
 * Date: December 3, 2026
 ******************************************************************************/
 
#include "door.h"
#include "dio.h"
#include "systick.h"
#include "tm4c123gh6pm.h"
 
#define PA4_BIT     (1 << 4)
 
static volatile uint8_t edgeSeen = 0;       /* set by the ISR             */
static volatile uint32_t lastEdgeMs = 0;    /* time of the latest edge    */
static uint8_t stableState;                 /* confirmed level of PA4     */
 
/*
 * Door_Init
 * 1. PA4 = input with internal pull-up (the other reed wire is on GND).
 * 2. Interrupt on BOTH edges: opening and closing both matter.
 */
void Door_Init(void)
{
    DIO_Init(DOOR_PORT, DOOR_PIN, INPUT);
    DIO_SetPUR(DOOR_PORT, DOOR_PIN, ENABLE);
 
    GPIO_PORTA_IS_R &= ~PA4_BIT;    /* edge-sensitive (not level)      */
    GPIO_PORTA_IBE_R |= PA4_BIT;    /* both edges                      */
    GPIO_PORTA_ICR_R = PA4_BIT;     /* clear any old flag              */
    GPIO_PORTA_IM_R |= PA4_BIT;     /* unmask: PA4 may interrupt       */
    NVIC_EN0_R |= (1 << 0);         /* GPIO Port A is interrupt 0      */
 
    stableState = DIO_ReadPin(DOOR_PORT, DOOR_PIN);
}
 
/*
 * GPIOPortA_Handler
 * Runs on every edge of PA4, including each contact bounce.
 * It only records WHEN the last edge happened.
 */
void GPIOPortA_Handler(void)
{
    GPIO_PORTA_ICR_R = PA4_BIT;     /* acknowledge */
    lastEdgeMs = Millis();
    edgeSeen = 1;
}
 
/*
 * Door_Update
 * After an edge, wait until the pin has been quiet for 50 ms,
 * then read it once. Bounces just push lastEdgeMs forward.
 */
uint8_t Door_Update(uint32_t nowMs)
{
    uint8_t raw;
 
    if (edgeSeen && ((nowMs - lastEdgeMs) >= DOOR_DEBOUNCE_MS))
    {
        edgeSeen = 0;
        raw = DIO_ReadPin(DOOR_PORT, DOOR_PIN);
        if (raw != stableState)
        {
            stableState = raw;
            return 1;
        }
    }
    return 0;
}
 
/*
 * Door_GetState
 */
uint8_t Door_GetState(void)
{
    return (stableState == 1) ? DOOR_OPEN : DOOR_CLOSED;
}
 
