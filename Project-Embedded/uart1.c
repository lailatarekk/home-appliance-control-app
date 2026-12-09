/******************************************************************************
 * File: uart1.c
 * Module: UART1 (Universal Asynchronous Receiver/Transmitter)
 * Description: Source file for TM4C123GH6PM UART1 Driver (Register Level)
 *              Interrupt-driven receive with a ring buffer.
 * Author: Ahmedhh
 * Date: December 3, 2026
 ******************************************************************************/
 
#include "uart1.h"
#include "tm4c123gh6pm.h"
 
/******************************************************************************
 *                              Ring buffer                                    *
 * UART1_Handler writes at rxHead, the main loop reads at rxTail.              *
 * Empty when rxHead == rxTail.                                                *
 ******************************************************************************/
 
static volatile char rxBuffer[UART1_RX_BUFFER_SIZE];
static volatile uint8_t rxHead = 0;
static volatile uint8_t rxTail = 0;
 
/******************************************************************************
 *                          Function Implementations                           *
 ******************************************************************************/
 
/*
 * UART1_Init
 *
 * Baud Rate Calculation:
 *   BRD  = 16,000,000 / (16 * 9600) = 104.166667
 *   BRDI = 104
 *   UARTFBRD[DIVFRAC] = integer(0.166667 * 64 + 0.5) = integer(11.17) = 11
 *   Real baud = 16,000,000 / (16 * (104 + 11/64)) = 9599.5  (error 0.005 %)
 */
void UART1_Init(void)
{
    volatile uint32_t delay;
 
    /* 1. Enable clock for UART1 and GPIOB */
    SYSCTL_RCGCUART_R |= 0x02;      /* UART1 clock (bit 1) */
    delay = SYSCTL_RCGCUART_R;
    SYSCTL_RCGCGPIO_R |= 0x02;      /* PORTB clock (bit 1) */
    delay = SYSCTL_RCGCGPIO_R;
 
    /* 2. Disable UART1 before configuration */
    UART1_CTL_R &= ~UART_CTL_UARTEN;
 
    /* 3. Baud rate 9600 */
    UART1_IBRD_R = 104;             /* Integer part */
    UART1_FBRD_R = 11;              /* Fractional part */
 
    /* 4. 8 data bits, no parity, 1 stop bit, FIFOs OFF -> one interrupt per byte */
    UART1_LCRH_R = UART_LCRH_WLEN_8;
 
    /* 5. PB0 (U1Rx) and PB1 (U1Tx) */
    GPIO_PORTB_AFSEL_R |= 0x03;     /* Alternate function on PB0, PB1 */
    GPIO_PORTB_PCTL_R = (GPIO_PORTB_PCTL_R & 0xFFFFFF00) | 0x00000011; /* PMC0 = PMC1 = 1 (UART) */
    GPIO_PORTB_DEN_R |= 0x03;       /* Digital enable */
    GPIO_PORTB_AMSEL_R &= ~0x03;    /* No analog */
 
    /* 6. Receive interrupt */
    UART1_ICR_R = UART_ICR_RXIC;    /* Clear any old flag */
    UART1_IM_R |= UART_IM_RXIM;     /* Interrupt when a byte arrives */
    NVIC_EN0_R |= (1 << 6);         /* UART1 is interrupt number 6 in the NVIC */
 
    /* 7. Enable UART, transmitter and receiver */
    UART1_CTL_R = (UART_CTL_UARTEN | UART_CTL_TXE | UART_CTL_RXE);
}
 
/*
 * UART1_Handler
 * Runs automatically for every received byte. Keep it short:
 * copy the byte into the ring buffer and clear the flag.
 */
void UART1_Handler(void)
{
    uint8_t next;
    char c;
 
    while ((UART1_FR_R & UART_FR_RXFE) == 0)        /* while a byte is waiting */
    {
        c = (char)(UART1_DR_R & 0xFF);
        next = (uint8_t)((rxHead + 1) % UART1_RX_BUFFER_SIZE);
        if (next != rxTail)                         /* buffer full? drop the byte */
        {
            rxBuffer[rxHead] = c;
            rxHead = next;
        }
    }
    UART1_ICR_R = UART_ICR_RXIC;                    /* acknowledge the interrupt */
}
 
/*
 * UART1_SendChar
 * Waits until the transmitter can take a byte (TXFF = 0), then writes it.
 */
void UART1_SendChar(char data)
{
    while ((UART1_FR_R & UART_FR_TXFF) != 0);
    UART1_DR_R = data;
}
 
/*
 * UART1_SendString
 */
void UART1_SendString(const char *str)
{
    while (*str != '\0')
    {
        UART1_SendChar(*str);
        str++;
    }
}
 
/*
 * UART1_IsDataAvailable
 */
uint8_t UART1_IsDataAvailable(void)
{
    return (rxHead != rxTail) ? 1 : 0;
}
 
/*
 * UART1_ReadChar
 */
char UART1_ReadChar(void)
{
    char c = rxBuffer[rxTail];
    rxTail = (uint8_t)((rxTail + 1) % UART1_RX_BUFFER_SIZE);
    return c;
}