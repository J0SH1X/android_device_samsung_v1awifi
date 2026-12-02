#!/system/bin/sh
# S Pen button actions (button only reports while the pen hovers):
#   click        -> screenshot
#   double click -> note-taking app (CREATE_NOTE intent, e.g. Pen Notes)
#   long press   -> partial screenshot: capture, then open it in an editor to crop
DEV=$(for e in /sys/class/input/event*; do grep -q Wacom $e/device/name && echo /dev/input/${e##*/}; done | head -1)
[ -n "$DEV" ] || exit 1
now() { date +%s%3N; }
last_up=0
pending=0
partial() {
	f=/sdcard/Pictures/Screenshots/Screenshot_$(date +%Y%m%d-%H%M%S)_spen.png
	mkdir -p /sdcard/Pictures/Screenshots
	screencap -p "$f"
	am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://$f" >/dev/null 2>&1
	sleep 1
	id=$(content query --uri content://media/external/images/media --projection _id \
		--where "_display_name='${f##*/}'" 2>/dev/null | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -1)
	[ -n "$id" ] && am start -a android.intent.action.EDIT -t image/png \
		-d content://media/external/images/media/$id --grant-read-uri-permission >/dev/null 2>&1
}
getevent -l "$DEV" | while read -r type code val; do
	[ "$code" = BTN_STYLUS ] || continue
	t=$(now)
	if [ "$val" = DOWN ]; then
		down=$t
	elif [ "$val" = UP ]; then
		dt=$((t - down))
		if [ $dt -ge 700 ]; then
			partial &
			pending=0
		elif [ $pending = 1 ] && [ $((t - last_up)) -lt 500 ]; then
			pending=0
			kill $timer 2>/dev/null
			am start -a android.intent.action.CREATE_NOTE >/dev/null 2>&1 &
		else
			pending=1
			last_up=$t
			( sleep 0.5; input keyevent KEYCODE_SYSRQ ) &
			timer=$!
		fi
	fi
done
