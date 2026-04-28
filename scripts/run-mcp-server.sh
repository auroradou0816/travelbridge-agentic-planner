#!/usr/bin/env bash

mvn spring-boot:run \
  -Dspring-boot.run.main-class=com.auroradou.travelbridge.mcp.McpServerApplication \
  -Dspring-boot.run.profiles=mcp-server
