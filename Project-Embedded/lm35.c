/******************************************************************************
 * File: lm35.c
 * Module: LM35 HAL (Temperature sensor)
 * Description: LM35 OUT on PE3 (AIN0), 10 mV per degree C
 * Author: Ahmedhh
 * Date: December 2, 2026
 ******************************************************************************/
 
#include "lm35.h"
#include "adc.h"
 
/*
 * LM35_Init
 * Reuses the course ADC driver: ADC0, SS3, software trigger, PE3 analog.
 */
void LM35_Init(void)
{
    ADC_Init(LM35_ADC_CHANNEL);
}
 
/*
 * LM35_ReadTenths
 *   raw (0..4095) -> millivolts (0..3300) -> tenths of a degree
 *   Example: 27.5 C -> 275 mV -> raw ~ 341 -> 341*3300/4095 = 274 -> 27.4 C
 */
int16_t LM35_ReadTenths(void)
{
    uint32_t sum = 0;
    uint8_t i;
 
    for (i = 0; i < LM35_SAMPLES; i++)
    {
        sum += ADC_Read();
    }
 
    return (int16_t)ADC_ToMillivolts((uint16_t)(sum / LM35_SAMPLES));
}