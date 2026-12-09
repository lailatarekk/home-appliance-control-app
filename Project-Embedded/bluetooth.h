/******************************************************************************
 * File: bluetooth.h
 * Module: Bluetooth HAL (HC-05 on UART1)
 * Description: Sends and receives newline-terminated text lines
 * Author: Ahmedhh
 * Date: December 2, 2026
 ******************************************************************************/
 
#ifndef BLUETOOTH_H_
#define BLUETOOTH_H_
 
#include <stdint.h>
 
#define BT_LINE_MAX     24      /* Longest line we accept, e.g. "LIMIT:30" */
 
/* Starts UART1 at 9600 baud */
void BT_Init(void);
 
/* Sends text followed by '\n' */
void BT_SendLine(const char *text);
 
/*
 * BT_ReadLine
 * Non-blocking. Collects characters until '\n'.
 * Returns 1 and copies the line (without '\r' or '\n') into out when a line
 * is complete; returns 0 otherwise. out must hold BT_LINE_MAX bytes.
 */
uint8_t BT_ReadLine(char *out);
 
#endif /* BLUETOOTH_H_ */
 