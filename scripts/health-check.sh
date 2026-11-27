#!/usr/bin/env bash
curl -fsS http://localhost:8080/api/health && echo
curl -fsS http://localhost:8001/health && echo
