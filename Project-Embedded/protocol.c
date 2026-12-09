/******************************************************************************
 * File: protocol.c
 * Module: Protocol (App <-> Board text messages)
 * Description: Turns one received text line into a Command.
 * Author: Ahmedhh
 * Date: December 2, 2026
 ******************************************************************************/
 
#include "protocol.h"
 
/*
 * StartsWith
 * Returns a pointer to the text after prefix, or 0 if line does not start
 * with prefix. Example: StartsWith("LAMP:1", "LAMP:") -> "1"
 */
static const char *StartsWith(const char *line, const char *prefix)
{
    while (*prefix != '\0')
    {
        if (*line != *prefix)
        {
            return 0;
        }
        line++;
        prefix++;
    }
    return line;
}
 
/*
 * ParseBit
 * Accepts exactly "0" or "1". Returns 0/1, or -1 when invalid.
 */
static int16_t ParseBit(const char *text)
{
    if ((text[0] == '0' || text[0] == '1') && text[1] == '\0')
    {
        return text[0] - '0';
    }
    return -1;
}
 
/*
 * ParseWholeNumber
 * Accepts an optional '-' then 1 to 3 digits ("30", "-5", "100").
 * Returns 1 and stores the number in *value when valid, else 0.
 */
static uint8_t ParseWholeNumber(const char *text, int16_t *value)
{
    int16_t sign = 1;
    int16_t result = 0;
    uint8_t digits = 0;
 
    if (*text == '-')
    {
        sign = -1;
        text++;
    }
 
    while (*text != '\0')
    {
        if (*text < '0' || *text > '9' || digits == 3)
        {
            return 0;
        }
        result = (int16_t)(result * 10 + (*text - '0'));
        digits++;
        text++;
    }
 
    if (digits == 0)
    {
        return 0;
    }
 
    *value = (int16_t)(sign * result);
    return 1;
}
 
/*
 * Protocol_Parse
 * Checks the prefix, then the value part.
 */
Command Protocol_Parse(const char *line)
{
    Command cmd = {CMD_UNKNOWN, 0};
    const char *rest;
 
    if ((rest = StartsWith(line, "LAMP:")) != 0)
    {
        cmd.value = ParseBit(rest);
        cmd.type = (cmd.value >= 0) ? CMD_LAMP : CMD_UNKNOWN;
    }
    else if ((rest = StartsWith(line, "PLUG:")) != 0)
    {
        cmd.value = ParseBit(rest);
        cmd.type = (cmd.value >= 0) ? CMD_PLUG : CMD_UNKNOWN;
    }
    else if ((rest = StartsWith(line, "LIMIT:")) != 0)
    {
        if (ParseWholeNumber(rest, &cmd.value))
        {
            cmd.type = CMD_LIMIT;
        }
    }
    else if ((rest = StartsWith(line, "STATUS?")) != 0 && *rest == '\0')
    {
        cmd.type = CMD_STATUS;
    }
 
    if (cmd.type == CMD_UNKNOWN)
    {
        cmd.value = 0;
    }
    return cmd;
}