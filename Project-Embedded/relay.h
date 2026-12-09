/******************************************************************************
 * File: relay.h
 * Module: Relay HAL (Hardware Abstraction Layer)
 * Description: Lamp relay (PA2) and plug relay (PA3) on a 2-channel module
 * Author: Ahmedhh
 * Date: December 2, 2026
 ******************************************************************************/
 
#ifndef RELAY_H_
#define RELAY_H_
 
#include <stdint.h>
#include "dio.h"
 
/******************************************************************************
 *                              Definitions                                    *
 ******************************************************************************/
 
/* Relay identifiers */
#define RELAY_LAMP          0
#define RELAY_PLUG          1
 
/* Pin map (fixed for every team) */
#define RELAY_PORT          PORTA
#define RELAY_LAMP_PIN      PIN2
#define RELAY_PLUG_PIN      PIN3
 
/*
 * Most 5 V relay modules with an optocoupler are ACTIVE-LOW:
 *   IN = LOW  -> relay ON  (LED on, contact COM-NO closed)
 *   IN = HIGH -> relay OFF
 * Check your module (H/L jumper). If yours is active-HIGH, change to HIGH.
 */
#define RELAY_ACTIVE_LEVEL  LOW
 
#define RELAY_OFF           0
#define RELAY_ON            1
 
/******************************************************************************
 *                          Function Prototypes                                *
 ******************************************************************************/
 
/* Configures PA2 and PA3 as outputs and switches both relays OFF */
void Relay_Init(void);
 
/* Switches one relay: relay = RELAY_LAMP or RELAY_PLUG, state = RELAY_ON/OFF */
void Relay_Set(uint8_t relay, uint8_t state);
 
/* Returns the last commanded state of a relay (RELAY_ON/RELAY_OFF) */
uint8_t Relay_Get(uint8_t relay);
 
#endif /* RELAY_H_ */
 