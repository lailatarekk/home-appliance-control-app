/******************************************************************************
 * File: lm35.h
 * Module: LM35 HAL (Temperature sensor)
 * Description: LM35 OUT on PE3 (AIN0), 10 mV per degree C
 * Author: Ahmedhh
 * Date: December 2, 2026
 ******************************************************************************/
 
#ifndef LM35_H_
#define LM35_H_
 
#include <stdint.h>
 
#define LM35_ADC_CHANNEL    0       /* PE3 = AIN0 */
#define LM35_SAMPLES        16      /* Average 16 readings to reduce noise */
 
/* Initializes ADC0 SS3 on AIN0 */
void LM35_Init(void);
 
/*
 * LM35_ReadTenths
 * Returns the temperature in tenths of a degree: 275 means 27.5 C.
 * Trick: 10 mV per C  ->  1 mV = 0.1 C  ->  millivolts == tenths of a degree.
 */
int16_t LM35_ReadTenths(void);
 
#endif /* LM35_H_ */
 
