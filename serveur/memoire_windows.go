package main

import (
	"os/exec"
	"syscall"
	"unsafe"
)

func memoireGo() int {
	// MEMORYSTATUSEX : taille, charge, puis 7 compteurs 64 bits dont le premier est la mémoire totale.
	m := struct {
		taille, charge uint32
		total          uint64
		reste          [6]uint64
	}{taille: 64}
	syscall.NewLazyDLL("kernel32.dll").NewProc("GlobalMemoryStatusEx").Call(uintptr(unsafe.Pointer(&m)))
	return int((m.total + 1<<29) >> 30)
}

// isoler place Java dans son propre groupe : Windows ne lui transmet plus Ctrl+C.
func isoler(cmd *exec.Cmd) {
	cmd.SysProcAttr = &syscall.SysProcAttr{CreationFlags: syscall.CREATE_NEW_PROCESS_GROUP}
}
