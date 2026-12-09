/******************************************************************************
 * File: protocol.h
 * Module: Protocol (App <-> Board text messages)
 * Description: Turns one received text line into a Command.
 *              Pure C logic: no registers.
 * Author: Ahmedhh
 * Date: December 2, 2026
 ******************************************************************************/
 
#ifndef PROTOCOL_H_
#define PROTOCOL_H_
 
#include <stdint.h>
 
/* Every command the app may send */
typedef enum
{
    CMD_LAMP,       /* "LAMP:1" / "LAMP:0"  */
    CMD_PLUG,       /* "PLUG:1" / "PLUG:0"  */
    CMD_LIMIT,      /* "LIMIT:30"           */
    CMD_STATUS,     /* "STATUS?"            */
    CMD_UNKNOWN     /* anything else        */
} CommandType;
 
/* A parsed command: what to do and with which number */
typedef struct
{
    CommandType type;
    int16_t value;
} Command;
 
/*
 * Protocol_Parse
 * line: text without '\n', e.g. "LIMIT:30"
 * Returns the command. Invalid text gives type CMD_UNKNOWN.
 */
Command Protocol_Parse(const char *line);
 
#endif /* PROTOCOL_H_ */