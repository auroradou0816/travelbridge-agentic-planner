#!/usr/bin/env bash

mvn spring-boot:run \
  -Dspring-boot.run.main-class=com.loiane.springfly.mcp.McpServerApplication \
  -Dspring-boot.run.profiles=mcp-server
