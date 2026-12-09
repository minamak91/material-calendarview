package com.prolificinteractive.materialcalendarview;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager.widget.ViewPager;

/**
 * Custom ViewPager that allows swiping to be disabled.
 */
class CalendarPager extends RtlViewPager {

    /**
     * Notified right after a touch gesture on this pager finishes, once it is safe again to
     * replace the adapter. Lets owners defer such work without polling {@link #isUserInteracting()}.
     */
    interface OnInteractionEndListener {
        void onInteractionEnd();
    }

    private boolean pagingEnabled = true;
    private boolean userInteracting = false;
    @Nullable
    private OnInteractionEndListener interactionEndListener;

    public CalendarPager(@NonNull final Context context) {
        super(context);
    }

    public CalendarPager(@NonNull final Context context, @Nullable final AttributeSet attrs) {
        super(context, attrs);
    }

    /**
     * @return is this viewpager allowed to page
     */
    public boolean isPagingEnabled() {
        return pagingEnabled;
    }

    /**
     * enable disable viewpager scroll
     *
     * @param pagingEnabled false to disable paging, true for paging (default)
     */
    public void setPagingEnabled(boolean pagingEnabled) {
        this.pagingEnabled = pagingEnabled;
    }

    public void setOnInteractionEndListener(@Nullable OnInteractionEndListener listener) {
        this.interactionEndListener = listener;
    }

    /**
     * Clears the interaction flag and notifies the listener, but only on a real true -> false
     * transition so listeners aren't called for gestures that never marked us as interacting.
     */
    private void endUserInteraction() {
        if (!userInteracting) {
            return;
        }
        userInteracting = false;
        if (interactionEndListener != null) {
            interactionEndListener.onInteractionEnd();
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        // onInterceptTouchEvent() sees every event of every gesture that reaches this pager -
        // including ACTION_DOWN - even when a child (e.g. a tapped DayView) ends up handling it
        // and this pager never intercepts. onTouchEvent() below is only called once interception
        // actually happens, which for a normal swipe starts at ACTION_MOVE, not ACTION_DOWN. So
        // the gesture-start/never-intercepted bookkeeping has to live here.
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            userInteracting = true;
        }
        boolean intercepted = pagingEnabled && super.onInterceptTouchEvent(ev);
        if (!intercepted && (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)) {
            // Never intercepted (e.g. a plain tap fully consumed by a child view), so
            // onTouchEvent() below never runs for this gesture and won't clear the flag itself.
            endUserInteraction();
        }
        return intercepted;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        // TODO: There is an issue inside ViewPager class so that the infoForCurrentScrollPosition() function
        //  return null value of the current item scrolling position. This happened when the user wanted to
        //  click on calendar day and scrolling to next month of the calendar. We can enhance this issue later.
        int action = ev.getActionMasked();
        try {
            return pagingEnabled && super.onTouchEvent(ev);
        } catch (Exception exception) {
            return false;
        } finally {
            // Only clear the flag after super.onTouchEvent() has fully finished handling
            // ACTION_UP/ACTION_CANCEL. ViewPager can synchronously fire onPageSelected() from
            // inside that call, and a listener-triggered commit() must still see us as
            // interacting at that point, or it races the gesture it's meant to defer around.
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                endUserInteraction();
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        // A gesture in flight when we're detached may never deliver its ACTION_UP/ACTION_CANCEL.
        // Without this the flag would stay true forever and every later commit() would be
        // deferred and never applied, silently freezing the calendar.
        endUserInteraction();
        super.onDetachedFromWindow();
    }

    /**
     * @return true while a finger is down on the pager (between ACTION_DOWN and ACTION_UP/CANCEL).
     * Used to defer adapter-replacing operations (see {@link MaterialCalendarView\#commit}) that would
     * otherwise race with {@link ViewPager#onTouchEvent} and crash with an IndexOutOfBoundsException.
     */
    public boolean isUserInteracting() {
        return userInteracting;
    }

    @Override
    public boolean canScrollVertically(int direction) {
        /**
         * disables scrolling vertically when paging disabled, fixes scrolling
         * for nested {@link ViewPager}
         */
        return pagingEnabled && super.canScrollVertically(direction);
    }

    @Override
    public boolean canScrollHorizontally(int direction) {
        /**
         * disables scrolling horizontally when paging disabled, fixes scrolling
         * for nested {@link ViewPager}
         */
        return pagingEnabled && super.canScrollHorizontally(direction);
    }
}
