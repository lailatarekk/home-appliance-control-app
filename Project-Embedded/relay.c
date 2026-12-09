/******************************************************************************
 * File: relay.c
 * Module: Relay HAL (Hardware Abstraction Layer)
 * Description: Lamp relay (PA2) and plug relay (PA3) on a 2-channel module
 * Author: Ahmedhh
 * Date: December 2, 2026
 ******************************************************************************/
 
#include "relay.h"
#include "dio.h"
 
/* Remembers the logical state of each relay (index = RELAY_LAMP / RELAY_PLUG) */
static uint8_t relayState[2] = {RELAY_OFF, RELAY_OFF};
 
/*
 * GetPin
 * Maps a relay identifier to its TM4C123 pin.
 */
static uint8_t GetPin(uint8_t relay)
{
    return (relay == RELAY_LAMP) ? RELAY_LAMP_PIN : RELAY_PLUG_PIN;
}
 
/*
 * Relay_Init
 * PA2 and PA3 become outputs, then both relays are switched OFF.
 */
void Relay_Init(void)
{
    DIO_Init(RELAY_PORT, RELAY_LAMP_PIN, OUTPUT);
    DIO_Init(RELAY_PORT, RELAY_PLUG_PIN, OUTPUT);
 
    Relay_Set(RELAY_LAMP, RELAY_OFF);
    Relay_Set(RELAY_PLUG, RELAY_OFF);
}
 
/*
 * Relay_Set
 * ON  -> write the active level   (LOW on an active-low module)
 * OFF -> write the inactive level (HIGH on an active-low module)
 */
void Relay_Set(uint8_t relay, uint8_t state)
{
    uint8_t level;
 
    if (state == RELAY_ON)
    {
        level = RELAY_ACTIVE_LEVEL;
    }
    else
    {
        level = !RELAY_ACTIVE_LEVEL;
    }
 
    DIO_WritePin(RELAY_PORT, GetPin(relay), level);
    relayState[relay] = state;
}
 
/*
 * Relay_Get
 * Returns the last state written with Relay_Set.
 */
uint8_t Relay_Get(uint8_t relay)
{
    return relayState[relay];
}
