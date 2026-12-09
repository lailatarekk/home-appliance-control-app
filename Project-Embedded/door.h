/******************************************************************************
 * File: door.h
 * Module: Door HAL (Magnetic reed switch)
 * Description: Door status on PA4 (other switch wire to GND).
 *              A GPIO edge interrupt tells us the moment the door moves;
 *              the main loop confirms the level after 50 ms (debounce).
 * Author: Ahmedhh
 * Date: December 3, 2026
 ******************************************************************************/
 
#ifndef DOOR_H_
#define DOOR_H_
 
#include <stdint.h>
#include "dio.h"
 
#define DOOR_PORT           PORTA
#define DOOR_PIN            PIN4
 
/*
 * Magnet near (door closed) -> switch closed -> PA4 pulled to GND -> 0
 * Magnet away (door open)   -> switch open   -> internal pull-up -> 1
 */
#define DOOR_CLOSED         0
#define DOOR_OPEN           1
 
#define DOOR_DEBOUNCE_MS    50      /* wait for the contacts to stop bouncing */
 
/* PA4 input with pull-up, interrupt on both edges (NVIC interrupt 0) */
void Door_Init(void);
 
/*
 * Door_Update
 * Call from the main loop with nowMs = Millis().
 * Returns 1 only when the door really changed state, else 0.
 */
uint8_t Door_Update(uint32_t nowMs);
 
/* DOOR_OPEN or DOOR_CLOSED */
uint8_t Door_GetState(void);
 
/* Interrupt service routine (vector table in startup_ewarm.c) */
void GPIOPortA_Handler(void);
 
#endif /* DOOR_H_ */
 