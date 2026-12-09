/******************************************************************************
 * File: uart1.h
 * Module: UART1 (Universal Asynchronous Receiver/Transmitter)
 * Description: Header file for TM4C123GH6PM UART1 Driver (Register Level)
 *              Receive is INTERRUPT driven: every received byte is stored
 *              by UART1_Handler in a ring buffer, so no byte is ever lost
 *              while the main loop is busy.
 * Author: Ahmedhh
 * Date: December 3, 2026
 *
 * Configuration:
 *   - UART1 (PB0: U1Rx  <- HC-05 TXD,  PB1: U1Tx -> HC-05 RXD)
 *   - Baud Rate: 9600   (HC-05 default)
 *   - Data: 8 bits, Parity: None, Stop: 1 bit, FIFOs off (1 interrupt per byte)
 *   - System Clock: 16 MHz
 ******************************************************************************/
 
#ifndef UART1_H_
#define UART1_H_
 
#include <stdint.h>
 
#define UART1_RX_BUFFER_SIZE    64      /* bytes kept until the main loop reads them */
 
/*
 * UART1_Init
 * 9600 baud, 8N1 on PB0/PB1, receive interrupt enabled (NVIC interrupt 6).
 */
void UART1_Init(void);
 
/*
 * UART1_SendChar
 * Transmits a single character. Waits while the transmitter is busy.
 */
void UART1_SendChar(char data);
 
/*
 * UART1_SendString
 * Transmits a null-terminated string.
 */
void UART1_SendString(const char *str);
 
/*
 * UART1_IsDataAvailable
 * Returns 1 if the ring buffer holds at least one received character.
 */
uint8_t UART1_IsDataAvailable(void);
 
/*
 * UART1_ReadChar
 * Takes the oldest character out of the ring buffer.
 * Call only when UART1_IsDataAvailable() returned 1.
 */
char UART1_ReadChar(void);
 
/*
 * UART1_Handler
 * Interrupt service routine (vector table in startup_ewarm.c).
 */
void UART1_Handler(void);
 
#endif /* UART1_H_ */
 
