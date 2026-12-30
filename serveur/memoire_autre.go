//go:build !windows

package main

import (
	"os/exec"
	"syscall"
)

func memoireGo() int { return 8 }

func isoler(cmd *exec.Cmd) { cmd.SysProcAttr = &syscall.SysProcAttr{Setpgid: true} }
