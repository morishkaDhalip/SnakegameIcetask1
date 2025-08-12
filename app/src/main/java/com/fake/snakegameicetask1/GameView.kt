// GameView.kt
package com.fake.snakegameicetask1

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Point
import android.util.AttributeSet
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.Button
import kotlin.random.Random

class GameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : SurfaceView(context, attrs), SurfaceHolder.Callback {

    private lateinit var thread: GameThread
    private val paint = Paint()
    private var snake = mutableListOf(Point(5, 5))
    private var dir = Direction.RIGHT
    private var food = Point(10, 10)
    private var cellSize = 40
    private var score = 0
    var onGameOver: ((score: Int) -> Unit)? = null

    init {
        holder.addCallback(this)
        isFocusable = true

        setOnTouchListener(SwipeListener(context) { direction ->
            changeDir(direction)
        })
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        thread = GameThread(holder, this)
        thread.running = true
        thread.start()
        food = randomFood()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        thread.running = false
        thread.join()
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        drawBoard(canvas)
    }

    private fun drawBoard(canvas: Canvas) {
        canvas.drawColor(Color.BLACK)

        paint.color = Color.GREEN
        for (p in snake) {
            canvas.drawRect(
                (p.x * cellSize).toFloat(), (p.y * cellSize).toFloat(),
                ((p.x + 1) * cellSize).toFloat(), ((p.y + 1) * cellSize).toFloat(),
                paint
            )
        }

        paint.color = Color.RED
        canvas.drawRect(
            (food.x * cellSize).toFloat(), (food.y * cellSize).toFloat(),
            ((food.x + 1) * cellSize).toFloat(), ((food.y + 1) * cellSize).toFloat(),
            paint
        )
    }

    fun update() {
        val head = snake.first()
        val newHead = when (dir) {
            Direction.UP -> Point(head.x, head.y - 1)
            Direction.DOWN -> Point(head.x, head.y + 1)
            Direction.LEFT -> Point(head.x - 1, head.y)
            Direction.RIGHT -> Point(head.x + 1, head.y)
        }

        if (newHead.x < 0 || newHead.y < 0 ||
            newHead.x >= width / cellSize || newHead.y >= height / cellSize ||
            snake.contains(newHead)
        ) {
            onGameOver?.invoke(score)
            thread.running = false
            return
        }

        snake.add(0, newHead)

        if (newHead == food) {
            score += 10
            food = randomFood()
        } else {
            snake.removeAt(snake.lastIndex)
        }
    }

    private fun randomFood(): Point {
        val maxX = width / cellSize
        val maxY = height / cellSize
        var p: Point
        do {
            p = Point(Random.nextInt(maxX), Random.nextInt(maxY))
        } while (snake.contains(p))
        return p
    }

    fun changeDir(newDir: Direction) {
        if (!newDir.isOpposite(dir)) dir = newDir
    }

    fun setDirectionButtons(
        btnUp: Button,
        btnDown: Button,
        btnLeft: Button,
        btnRight: Button
    ) {
        btnUp.setOnClickListener { changeDir(Direction.UP) }
        btnDown.setOnClickListener { changeDir(Direction.DOWN) }
        btnLeft.setOnClickListener { changeDir(Direction.LEFT) }
        btnRight.setOnClickListener { changeDir(Direction.RIGHT) }
    }
}

enum class Direction {
    UP, DOWN, LEFT, RIGHT;

    fun isOpposite(other: Direction): Boolean {
        return (this == UP && other == DOWN) ||
                (this == DOWN && other == UP) ||
                (this == LEFT && other == RIGHT) ||
                (this == RIGHT && other == LEFT)
    }
}

class GameThread(
    private val surfaceHolder: SurfaceHolder,
    private val gameView: GameView
) : Thread() {
    var running = false

    override fun run() {
        while (running) {
            val canvas = surfaceHolder.lockCanvas()
            canvas?.let {
                synchronized(surfaceHolder) {
                    gameView.update()
                    gameView.draw(it)
                }
                surfaceHolder.unlockCanvasAndPost(it)
            }
            sleep(120)
        }
    }
}
