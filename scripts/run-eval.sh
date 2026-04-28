#!/usr/bin/env bash
set -e

if [ -z "$DEEPSEEK_API_KEY" ]; then
  echo "ERROR: DEEPSEEK_API_KEY required" >&2
  exit 1
fi

rm -f target/eval-report.md
mvn test -Dtest='*EvalTest' -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false

mkdir -p docs
cp target/eval-report.md docs/eval-report-sample.md

echo ""
echo "==== Eval Report ===="
cat target/eval-report.md
